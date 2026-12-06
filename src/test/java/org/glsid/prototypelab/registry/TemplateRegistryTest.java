package org.glsid.prototypelab.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.List;

import org.glsid.prototypelab.model.AuditMetadata;
import org.glsid.prototypelab.model.FirewallRule;
import org.glsid.prototypelab.model.VmTemplate;
import org.glsid.prototypelab.model.VolumeSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TemplateRegistryTest {

    private TemplateRegistry registry;

    @BeforeEach
    void setUp() {
        registry = new TemplateRegistry();
    }

    @Test
    void exposesTheThreeDefaultBaselinesInRegistrationOrder() {
        assertEquals(3, registry.size());
        assertEquals(
                List.of("ubuntu-web", "postgres-db", "k8s-worker"),
                List.copyOf(registry.names()));
        assertTrue(registry.contains("ubuntu-web"));
        assertTrue(registry.contains("postgres-db"));
        assertTrue(registry.contains("k8s-worker"));
    }

    @Test
    void lookupReturnsAnIndependentDeepClone() {
        VmTemplate clone = registry.get(TemplateRegistry.UBUNTU_WEB);
        assertEquals(TemplateRegistry.UBUNTU_WEB, clone.getName());

        clone.rename("ubuntu-web-prod-01");
        clone.addTag("production");
        clone.getFirewallRules().get(0).disable();
        clone.getVolumes().get(0).resize(100);
        clone.getAuditMetadata().recordRevision(
                "Production clone",
                Instant.parse("2026-12-01T09:10:11Z"));

        VmTemplate fresh = registry.get(TemplateRegistry.UBUNTU_WEB);
        assertEquals("ubuntu-web", fresh.getName());
        assertFalse(fresh.getTags().contains("production"));
        assertTrue(fresh.getFirewallRules().get(0).isEnabled());
        assertEquals(50, fresh.getVolumes().get(0).getSizeGb());
        assertEquals(1, fresh.getAuditMetadata().getRevisionNotes().size());
        assertNotSame(clone, fresh);
    }

    @Test
    void repeatedLookupsReturnDifferentCloneInstances() {
        VmTemplate first = registry.get(TemplateRegistry.POSTGRES_DB);
        VmTemplate second = registry.get(TemplateRegistry.POSTGRES_DB);

        assertNotSame(first, second);
        assertNotSame(first.getFirewallRules().get(0), second.getFirewallRules().get(0));
        assertNotSame(first.getVolumes().get(0), second.getVolumes().get(0));
        assertNotSame(first.getAuditMetadata(), second.getAuditMetadata());
    }

    @Test
    void registeredTemplatesAreDefensivelyCopied() {
        VmTemplate custom = new VmTemplate(
                "custom-web",
                "ubuntu-22.04-lts",
                "t3.small",
                List.of("custom"),
                List.of(new FirewallRule("allow-https", "tcp", 443, "0.0.0.0/0", true)),
                List.of(new VolumeSpec("root", 40, "/", "gp3", true)),
                new AuditMetadata(
                        "ops",
                        "CHG-4004",
                        Instant.parse("2026-01-01T08:00:00Z"),
                        Instant.parse("2026-01-01T08:00:00Z"),
                        List.of("Initial custom template")));

        registry.register("custom-web", custom);
        custom.addTag("changed-after-register");
        custom.getFirewallRules().get(0).disable();

        VmTemplate stored = registry.get("custom-web");
        assertFalse(stored.getTags().contains("changed-after-register"));
        assertTrue(stored.getFirewallRules().get(0).isEnabled());
    }

    @Test
    void unknownBaselineFailsWithAvailableNames() {
        IllegalArgumentException error = assertThrows(
                IllegalArgumentException.class,
                () -> registry.get("windows-iis"));

        assertTrue(error.getMessage().contains("windows-iis"));
        assertTrue(error.getMessage().contains("ubuntu-web"));
    }

    @Test
    void blankNamesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> registry.get("  "));
    }
}
