package org.glsid.prototypelab.runner;

import java.time.Instant;

import org.glsid.prototypelab.model.FirewallRule;
import org.glsid.prototypelab.model.VmTemplate;
import org.glsid.prototypelab.model.VolumeSpec;
import org.glsid.prototypelab.registry.TemplateRegistry;

/**
 * Demonstrates cloning registry baselines, customizing clones, and verifying
 * that nested state is not shared with the registry baseline.
 */
public final class LabRunner {

    private LabRunner() {
    }

    public static void main(String[] args) {
        TemplateRegistry registry = new TemplateRegistry();
        Instant changeTime = Instant.parse("2026-12-06T09:14:37Z");

        printSection("1. Registry baselines");
        System.out.println("Available templates: " + String.join(", ", registry.names()));
        System.out.println();

        VmTemplate productionWeb = registry.get(TemplateRegistry.UBUNTU_WEB);
        printSection("2. Clone of " + TemplateRegistry.UBUNTU_WEB);
        printTemplate(productionWeb);

        productionWeb.rename("ubuntu-web-prod-eu-01");
        productionWeb.setInstanceType("t3.large");
        productionWeb.addTag("production");
        productionWeb.addTag("eu-west-1a");
        productionWeb.addFirewallRule(
                new FirewallRule("allow-node-exporter", "tcp", 9100, "10.20.0.0/16", true));
        productionWeb.addVolume(
                new VolumeSpec("app-log-volume", 25, "/var/log/app", "gp3", true));
        productionWeb.getFirewallRules().stream()
                .filter(rule -> rule.getName().equals("allow-ssh"))
                .findFirst()
                .ifPresent(FirewallRule::disable);
        productionWeb.recordRevision(
                "Production customization: larger instance, metrics access, dedicated log volume, SSH disabled.",
                changeTime);

        printSection("3. Customized clone");
        printTemplate(productionWeb);

        VmTemplate freshBaseline = registry.get(TemplateRegistry.UBUNTU_WEB);
        printSection("4. Fresh lookup of the same baseline");
        printTemplate(freshBaseline);

        boolean isolated = freshBaseline.getName().equals(TemplateRegistry.UBUNTU_WEB)
                && !freshBaseline.getTags().contains("production")
                && freshBaseline.getFirewallRules().size() == 3
                && freshBaseline.getVolumes().size() == 1
                && freshBaseline.getVolumes().get(0).getSizeGb() == 50
                && freshBaseline.getFirewallRules().stream()
                        .filter(rule -> rule.getName().equals("allow-ssh"))
                        .findFirst()
                        .map(FirewallRule::isEnabled)
                        .orElse(false)
                && freshBaseline.getAuditMetadata().getRevisionNotes().size() == 1;

        System.out.println("Deep-copy isolation confirmed: " + isolated);
        System.out.println("Baseline and clone are separate instances: " + (freshBaseline != productionWeb));
        System.out.println();

        VmTemplate database = registry.get(TemplateRegistry.POSTGRES_DB);
        database.rename("postgres-db-eu-staging-02");
        database.addTag("staging");
        database.recordRevision("Staging database clone created from the registry baseline.", changeTime);

        VmTemplate worker = registry.get(TemplateRegistry.K8S_WORKER);
        worker.rename("k8s-worker-eu-prod-03");
        worker.addTag("autoscaling");
        worker.recordRevision("Worker clone prepared for an autoscaling node pool.", changeTime);

        printSection("5. Additional registry clones");
        System.out.println("postgres-db clone:");
        printTemplate(database);
        System.out.println("k8s-worker clone:");
        printTemplate(worker);
    }

    private static void printSection(String title) {
        System.out.println("=== " + title + " ===");
    }

    private static void printTemplate(VmTemplate template) {
        System.out.println("name          : " + template.getName());
        System.out.println("base image    : " + template.getBaseImage());
        System.out.println("instance type : " + template.getInstanceType());
        System.out.println("tags          : " + String.join(", ", template.getTags()));
        System.out.println("firewall rules:");
        template.getFirewallRules().forEach(rule -> System.out.printf(
                "  %-22s %s/%-5d from %-15s %s%n",
                rule.getName(),
                rule.getProtocol(),
                rule.getPort(),
                rule.getSourceCidr(),
                rule.isEnabled() ? "enabled" : "disabled"));
        System.out.println("volumes:");
        template.getVolumes().forEach(volume -> System.out.printf(
                "  %-18s %4d GB  %-28s %s%n",
                volume.getName(),
                volume.getSizeGb(),
                volume.getMountPath(),
                volume.getStorageClass()));
        System.out.println("total storage : " + template.getTotalStorageGb() + " GB");
        System.out.println("audit         : " + template.getAuditMetadata().getOwner()
                + ", ticket " + template.getAuditMetadata().getChangeTicket()
                + ", last modified " + template.getAuditMetadata().getLastModifiedAt());
        template.getAuditMetadata().getRevisionNotes()
                .forEach(note -> System.out.println("  note: " + note));
        System.out.println();
    }
}
