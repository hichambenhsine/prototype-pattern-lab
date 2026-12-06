package org.glsid.prototypelab.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * A reusable VM provisioning template. Both the collection fields and the
 * objects they contain are copied when a prototype is cloned.
 */
public final class VmTemplate implements Prototype<VmTemplate> {

    private String name;
    private final String baseImage;
    private String instanceType;
    private final List<String> tags;
    private final List<FirewallRule> firewallRules;
    private final List<VolumeSpec> volumes;
    private final AuditMetadata auditMetadata;

    public VmTemplate(String name, String baseImage, String instanceType,
                      List<String> tags, List<FirewallRule> firewallRules,
                      List<VolumeSpec> volumes, AuditMetadata auditMetadata) {
        this.name = ModelValidation.requireText(name, "name");
        this.baseImage = ModelValidation.requireText(baseImage, "baseImage");
        this.instanceType = ModelValidation.requireText(instanceType, "instanceType");
        this.tags = copyTags(tags);
        this.firewallRules = copyRules(firewallRules);
        this.volumes = copyVolumes(volumes);
        this.auditMetadata = Objects.requireNonNull(auditMetadata, "auditMetadata must not be null").copy();
    }

    @Override
    public VmTemplate copy() {
        return new VmTemplate(name, baseImage, instanceType, tags, firewallRules, volumes, auditMetadata);
    }

    public String getName() {
        return name;
    }

    public String getBaseImage() {
        return baseImage;
    }

    public String getInstanceType() {
        return instanceType;
    }

    public List<String> getTags() {
        return Collections.unmodifiableList(tags);
    }

    public List<FirewallRule> getFirewallRules() {
        return Collections.unmodifiableList(firewallRules);
    }

    public List<VolumeSpec> getVolumes() {
        return Collections.unmodifiableList(volumes);
    }

    public AuditMetadata getAuditMetadata() {
        return auditMetadata;
    }

    public int getTotalStorageGb() {
        return volumes.stream().mapToInt(VolumeSpec::getSizeGb).sum();
    }

    public void rename(String newName) {
        this.name = ModelValidation.requireText(newName, "name");
    }

    public void setInstanceType(String instanceType) {
        this.instanceType = ModelValidation.requireText(instanceType, "instanceType");
    }

    public void addTag(String tag) {
        tags.add(ModelValidation.requireText(tag, "tag"));
    }

    public boolean removeTag(String tag) {
        Objects.requireNonNull(tag, "tag must not be null");
        return tags.remove(tag.trim());
    }

    public void addFirewallRule(FirewallRule rule) {
        Objects.requireNonNull(rule, "rule must not be null");
        boolean duplicate = firewallRules.stream()
                .anyMatch(existing -> existing.getName().equals(rule.getName()));
        if (duplicate) {
            throw new IllegalArgumentException("firewall rule already exists: " + rule.getName());
        }
        firewallRules.add(rule.copy());
    }

    public boolean removeFirewallRule(String ruleName) {
        Objects.requireNonNull(ruleName, "ruleName must not be null");
        return firewallRules.removeIf(rule -> rule.getName().equals(ruleName.trim()));
    }

    public void addVolume(VolumeSpec volume) {
        Objects.requireNonNull(volume, "volume must not be null");
        boolean duplicate = volumes.stream()
                .anyMatch(existing -> existing.getName().equals(volume.getName()));
        if (duplicate) {
            throw new IllegalArgumentException("volume already exists: " + volume.getName());
        }
        volumes.add(volume.copy());
    }

    public boolean removeVolume(String volumeName) {
        Objects.requireNonNull(volumeName, "volumeName must not be null");
        return volumes.removeIf(volume -> volume.getName().equals(volumeName.trim()));
    }

    public void recordRevision(String note, Instant timestamp) {
        auditMetadata.recordRevision(note, timestamp);
    }

    private static List<String> copyTags(List<String> tags) {
        Objects.requireNonNull(tags, "tags must not be null");
        List<String> copy = new ArrayList<>(tags.size());
        for (String tag : tags) {
            copy.add(ModelValidation.requireText(tag, "tag"));
        }
        return copy;
    }

    private static List<FirewallRule> copyRules(List<FirewallRule> rules) {
        Objects.requireNonNull(rules, "firewallRules must not be null");
        List<FirewallRule> copy = new ArrayList<>(rules.size());
        for (FirewallRule rule : rules) {
            copy.add(Objects.requireNonNull(rule, "firewall rule must not be null").copy());
        }
        return copy;
    }

    private static List<VolumeSpec> copyVolumes(List<VolumeSpec> volumes) {
        Objects.requireNonNull(volumes, "volumes must not be null");
        List<VolumeSpec> copy = new ArrayList<>(volumes.size());
        for (VolumeSpec volume : volumes) {
            copy.add(Objects.requireNonNull(volume, "volume must not be null").copy());
        }
        return copy;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VmTemplate template)) {
            return false;
        }
        return name.equals(template.name)
                && baseImage.equals(template.baseImage)
                && instanceType.equals(template.instanceType)
                && tags.equals(template.tags)
                && firewallRules.equals(template.firewallRules)
                && volumes.equals(template.volumes)
                && auditMetadata.equals(template.auditMetadata);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, baseImage, instanceType, tags, firewallRules, volumes, auditMetadata);
    }

    @Override
    public String toString() {
        return "VmTemplate{name='%s', baseImage='%s', instanceType='%s', tags=%s, firewallRules=%s, volumes=%s, auditMetadata=%s}"
                .formatted(name, baseImage, instanceType, tags, firewallRules, volumes, auditMetadata);
    }
}
