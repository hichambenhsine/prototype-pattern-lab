package org.glsid.prototypelab.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VmTemplateTest {

    private static final Instant CREATED = Instant.parse("2026-01-10T08:00:00Z");
    private static final Instant MODIFIED = Instant.parse("2026-01-12T09:30:00Z");

    private VmTemplate baseline;

    @BeforeEach
    void setUp() {
        baseline = new VmTemplate(
                "ubuntu-web",
                "ubuntu-22.04-lts",
                "t3.medium",
                List.of("web", "ubuntu"),
                List.of(
                        new FirewallRule("allow-http", "tcp", 80, "0.0.0.0/0", true),
                        new FirewallRule("allow-ssh", "tcp", 22, "10.0.0.0/8", true)),
                List.of(new VolumeSpec("root-volume", 50, "/", "gp3", true)),
                new AuditMetadata(
                        "platform-team",
                        "CHG-1001",
                        CREATED,
                        MODIFIED,
                        List.of("Initial baseline")));
    }

    @Test
    void copyProducesEqualAndIndependentObjectGraph() {
        VmTemplate copy = baseline.copy();

        assertNotSame(baseline, copy);
        assertEquals(baseline, copy);
        assertNotSame(baseline.getFirewallRules().get(0), copy.getFirewallRules().get(0));
        assertNotSame(baseline.getVolumes().get(0), copy.getVolumes().get(0));
        assertNotSame(baseline.getAuditMetadata(), copy.getAuditMetadata());
    }

    @Test
    void tagChangesOnCloneDoNotLeakToBaseline() {
        VmTemplate copy = baseline.copy();

        copy.addTag("production");
        copy.removeTag("web");

        assertEquals(List.of("web", "ubuntu"), baseline.getTags());
        assertEquals(List.of("ubuntu", "production"), copy.getTags());
    }

    @Test
    void nestedFirewallRuleChangesStayInsideClone() {
        VmTemplate copy = baseline.copy();
        FirewallRule copiedRule = copy.getFirewallRules().get(0);

        copiedRule.disable();
        copiedRule.setSourceCidr("192.168.10.0/24");
        copiedRule.setPort(8080);

        FirewallRule baselineRule = baseline.getFirewallRules().get(0);
        assertTrue(baselineRule.isEnabled());
        assertEquals("0.0.0.0/0", baselineRule.getSourceCidr());
        assertEquals(80, baselineRule.getPort());
        assertFalse(copiedRule.isEnabled());
        assertEquals(8080, copiedRule.getPort());
    }

    @Test
    void nestedVolumeChangesStayInsideClone() {
        VmTemplate copy = baseline.copy();
        VolumeSpec copiedVolume = copy.getVolumes().get(0);

        copiedVolume.resize(120);
        copiedVolume.setEncrypted(false);

        VolumeSpec baselineVolume = baseline.getVolumes().get(0);
        assertEquals(50, baselineVolume.getSizeGb());
        assertTrue(baselineVolume.isEncrypted());
        assertEquals(120, copiedVolume.getSizeGb());
        assertFalse(copiedVolume.isEncrypted());
    }

    @Test
    void auditMetadataChangesStayInsideClone() {
        VmTemplate copy = baseline.copy();
        Instant revisionTime = Instant.parse("2026-02-01T11:22:33Z");

        copy.getAuditMetadata().recordRevision("Added monitoring rule", revisionTime);
        copy.getAuditMetadata().assignChangeTicket("CHG-2002");

        assertEquals(List.of("Initial baseline"), baseline.getAuditMetadata().getRevisionNotes());
        assertEquals("CHG-1001", baseline.getAuditMetadata().getChangeTicket());
        assertEquals(MODIFIED, baseline.getAuditMetadata().getLastModifiedAt());
        assertEquals(
                List.of("Initial baseline", "Added monitoring rule"),
                copy.getAuditMetadata().getRevisionNotes());
        assertEquals(revisionTime, copy.getAuditMetadata().getLastModifiedAt());
    }

    @Test
    void constructorDefensivelyCopiesMutableSources() {
        List<String> tags = new ArrayList<>(List.of("web"));
        List<FirewallRule> rules = new ArrayList<>(List.of(
                new FirewallRule("allow-https", "tcp", 443, "0.0.0.0/0", true)));
        List<VolumeSpec> volumes = new ArrayList<>(List.of(
                new VolumeSpec("data", 80, "/data", "gp3", true)));
        AuditMetadata audit = new AuditMetadata(
                "ops",
                "CHG-3003",
                CREATED,
                MODIFIED,
                List.of("Draft"));

        VmTemplate template = new VmTemplate(
                "custom",
                "ubuntu-22.04-lts",
                "t3.small",
                tags,
                rules,
                volumes,
                audit);

        tags.add("mutated");
        rules.get(0).disable();
        volumes.get(0).resize(160);
        audit.recordRevision("Changed after construction", Instant.parse("2026-03-01T10:00:00Z"));

        assertEquals(List.of("web"), template.getTags());
        assertTrue(template.getFirewallRules().get(0).isEnabled());
        assertEquals(80, template.getVolumes().get(0).getSizeGb());
        assertEquals(List.of("Draft"), template.getAuditMetadata().getRevisionNotes());
    }
}
