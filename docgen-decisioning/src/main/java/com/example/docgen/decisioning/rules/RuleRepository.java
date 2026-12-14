package com.example.docgen.decisioning.rules;

import com.example.docgen.decisioning.config.DecisioningProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.kie.api.KieServices;
import org.kie.api.io.Resource;
import org.kie.dmn.api.core.DMNModel;
import org.kie.dmn.api.core.DMNRuntime;
import org.kie.dmn.core.internal.utils.DMNRuntimeBuilder;
import org.kie.dmn.model.api.DecisionTable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;

/**
 * Loads every version of the rule set from the rule store at startup (and on reload),
 * validates each DMN model, and picks the version to use for a request.
 *
 * Rules are read at runtime from {@code docgen.rules.location}; they are not compiled into the jar.
 * A new rule version therefore needs a publish + reload, not a code release.
 */
@Component
public class RuleRepository {

    private static final Logger log = LoggerFactory.getLogger(RuleRepository.class);

    private final DecisioningProperties.Rules config;
    private final ResourceLoader resourceLoader;
    private final ObjectMapper mapper;

    private volatile String decisionName;
    private volatile List<RuleVersion> versions = List.of();

    public RuleRepository(DecisioningProperties props, ResourceLoader resourceLoader, ObjectMapper mapper) {
        this.config = props.rules();
        this.resourceLoader = resourceLoader;
        this.mapper = mapper;
        reload();
    }

    /** Loads all versions. If any version fails validation, nothing changes and the error is thrown. */
    public synchronized List<RuleVersion> reload() {
        String base = config.location().endsWith("/") ? config.location() : config.location() + "/";
        String setBase = base + config.ruleSet() + "/";
        JsonNode registry = readJson(setBase + "versions.json");
        String decision = registry.path("decision").asText("Document Selection");

        List<RuleVersion> loaded = new ArrayList<>();
        for (JsonNode v : registry.path("versions")) {
            String version = v.path("version").asText();
            String xml = readText(setBase + v.path("file").asText());
            DMNRuntime runtime = buildRuntime(version, xml);
            DMNModel model = runtime.getModels().get(0);
            if (model.getDecisionByName(decision) == null) {
                throw new RuleSetException("Rule version " + version + " has no decision named '" + decision + "'");
            }
            int ruleCount = model.getDecisionByName(decision).getDecision().getExpression() instanceof DecisionTable dt
                    ? dt.getRule().size() : 0;
            loaded.add(new RuleVersion(
                    config.ruleSet(), version,
                    RuleStatus.valueOf(v.path("status").asText("DRAFT")),
                    LocalDate.parse(v.path("effectiveFrom").asText()),
                    sha256(xml), ruleCount,
                    v.path("approvedBy").asText(null), v.path("notes").asText(null),
                    runtime, model));
        }
        loaded.sort(Comparator.comparing(RuleVersion::effectiveFrom));
        this.decisionName = decision;
        this.versions = List.copyOf(loaded);
        loaded.forEach(rv -> log.info("Loaded rule set {} v{} [{}] effective {} rules={} sha256={}",
                rv.ruleSet(), rv.version(), rv.status(), rv.effectiveFrom(), rv.ruleCount(), rv.sha256()));
        return this.versions;
    }

    public List<RuleVersion> versions() {
        return versions;
    }

    public String decisionName() {
        return decisionName;
    }

    /**
     * Chooses the version for a request.
     * <ul>
     *   <li>Pinned (e.g. regenerating a package): that exact version. DRAFT only if drafts are allowed here.</li>
     *   <li>Otherwise: the APPROVED version with the latest effective date on or before the reference date.</li>
     * </ul>
     */
    public RuleVersion resolve(LocalDate referenceDate, String pinnedVersion) {
        if (pinnedVersion != null && !pinnedVersion.isBlank()) {
            RuleVersion rv = versions.stream().filter(v -> v.version().equals(pinnedVersion)).findFirst()
                    .orElseThrow(() -> new RuleSetException("Unknown rule version " + pinnedVersion));
            if (rv.status() == RuleStatus.DRAFT && !config.allowDraft()) {
                throw new RuleSetException("Rule version " + pinnedVersion + " is a DRAFT; drafts are not allowed in this environment");
            }
            return rv;
        }
        Optional<RuleVersion> effective = versions.stream()
                .filter(v -> v.status() == RuleStatus.APPROVED)
                .filter(v -> !v.effectiveFrom().isAfter(referenceDate))
                .max(Comparator.comparing(RuleVersion::effectiveFrom));
        return effective.orElseThrow(() -> new RuleSetException(
                "No approved version of " + config.ruleSet() + " is effective on " + referenceDate));
    }

    private DMNRuntime buildRuntime(String version, String xml) {
        Resource resource = KieServices.get().getResources()
                .newReaderResource(new StringReader(xml), StandardCharsets.UTF_8.name())
                .setSourcePath(config.ruleSet() + "-" + version + ".dmn");
        DMNRuntime runtime = DMNRuntimeBuilder.fromDefaults()
                .buildConfiguration()
                .fromResources(List.of(resource))
                .getOrElseThrow(e -> new RuleSetException("Rule version " + version + " failed to compile: " + e.getMessage(), e));
        DMNModel model = runtime.getModels().get(0);
        if (model.hasErrors()) {
            throw new RuleSetException("Rule version " + version + " has errors: " + model.getMessages());
        }
        return runtime;
    }

    private JsonNode readJson(String location) {
        try (InputStream in = resourceLoader.getResource(location).getInputStream()) {
            return mapper.readTree(in);
        } catch (IOException e) {
            throw new RuleSetException("Cannot read " + location, e);
        }
    }

    private String readText(String location) {
        try (InputStream in = resourceLoader.getResource(location).getInputStream()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new RuleSetException("Cannot read " + location, e);
        }
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
