package com.example.docgen.decisioning;

import com.example.docgen.decisioning.rules.RuleRepository;
import com.example.docgen.decisioning.rules.RuleSetException;
import com.example.docgen.decisioning.rules.RuleVersion;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class RuleRepositoryTest {

    @Autowired RuleRepository rules;

    @Test
    void loadsAndValidatesEveryVersion() {
        assertThat(rules.versions()).extracting(RuleVersion::version).containsExactly("1.0.0", "1.1.0");
        assertThat(rules.versions()).extracting(RuleVersion::ruleCount).containsExactly(6, 7);
        assertThat(rules.versions()).allSatisfy(v -> assertThat(v.sha256()).hasSize(64));
    }

    @Test
    void picksTheVersionEffectiveOnTheReferenceDate() {
        assertThat(rules.resolve(LocalDate.parse("2026-12-31"), null).version()).isEqualTo("1.0.0");
        assertThat(rules.resolve(LocalDate.parse("2027-01-01"), null).version()).isEqualTo("1.1.0");
    }

    @Test
    void pinnedVersionWinsOverTheEffectiveDate() {
        assertThat(rules.resolve(LocalDate.parse("2027-06-01"), "1.0.0").version()).isEqualTo("1.0.0");
    }

    @Test
    void rejectsUnknownVersionsAndDatesBeforeAnyVersion() {
        assertThatThrownBy(() -> rules.resolve(LocalDate.parse("2027-01-01"), "9.9.9")).isInstanceOf(RuleSetException.class);
        assertThatThrownBy(() -> rules.resolve(LocalDate.parse("2025-06-01"), null)).isInstanceOf(RuleSetException.class);
    }

    @Test
    void reloadKeepsTheSameHashesWhenNothingChanged() {
        var before = rules.versions().stream().map(RuleVersion::sha256).toList();
        var after = rules.reload().stream().map(RuleVersion::sha256).toList();
        assertThat(after).isEqualTo(before);
    }
}
