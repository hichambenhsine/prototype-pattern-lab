package org.glsid.prototypelab.registry;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.glsid.prototypelab.model.AuditMetadata;
import org.glsid.prototypelab.model.FirewallRule;
import org.glsid.prototypelab.model.VmTemplate;
import org.glsid.prototypelab.model.VolumeSpec;

/**
 * Catalog of named baseline VM templates. The registry never exposes a
 * baseline instance directly: registration and lookup both use deep copies.
 */
public final class TemplateRegistry {

    public static final String UBUNTU_WEB = "ubuntu-web";
    public static final String POSTGRES_DB = "postgres-db";
    public static final String K8S_WORKER = "k8s-worker";

    private final Map<String, VmTemplate> baselines = new LinkedHashMap<>();

    public TemplateRegistry() {
        register(UBUNTU_WEB, ubuntuWebBaseline());
        register(POSTGRES_DB, postgresDbBaseline());
        register(K8S_WORKER, k8sWorkerBaseline());
    }

    /**
     * Registers a baseline under a name. The supplied template is copied so
     * later changes to the caller's object cannot alter the catalog.
     */
    public void register(String name, VmTemplate baseline) {
        String key = requireKey(name);
        Objects.requireNonNull(baseline, "baseline must not be null");
        baselines.put(key, baseline.copy());
    }

    /**
     * Returns an independent deep clone of the named baseline.
     *
     * @throws IllegalArgumentException when the name is blank or unknown
     */
    public VmTemplate get(String name) {
        String key = requireKey(name);
        VmTemplate baseline = baselines.get(key);
        if (baseline == null) {
            throw new IllegalArgumentException(
                    "Unknown baseline '" + key + "'. Available: " + String.join(", ", baselines.keySet()));
        }
        return baseline.copy();
    }

    public boolean contains(String name) {
        return baselines.containsKey(requireKey(name));
    }

    public Set<String> names() {
        return Collections.unmodifiableSet(new LinkedHashSet<>(baselines.keySet()));
    }

    public int size() {
        return baselines.size();
    }

    private static String requireKey(String name) {
        Objects.requireNonNull(name, "name must not be null");
        String key = name.trim();
        if (key.isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return key;
    }

    private static VmTemplate ubuntuWebBaseline() {
        return new VmTemplate(
                UBUNTU_WEB,
                "ubuntu-22.04-lts",
                "t3.medium",
                List.of("web", "ubuntu", "public"),
                List.of(
                        new FirewallRule("allow-http", "tcp", 80, "0.0.0.0/0", true),
                        new FirewallRule("allow-https", "tcp", 443, "0.0.0.0/0", true),
                        new FirewallRule("allow-ssh", "tcp", 22, "10.0.0.0/8", true)),
                List.of(new VolumeSpec("root-volume", 50, "/", "gp3", true)),
                new AuditMetadata(
                        "platform-team",
                        "CHG-1042",
                        Instant.parse("2026-02-10T08:15:27Z"),
                        Instant.parse("2026-02-10T08:15:27Z"),
                        List.of("Initial Ubuntu web baseline")));
    }

    private static VmTemplate postgresDbBaseline() {
        return new VmTemplate(
                POSTGRES_DB,
                "ubuntu-22.04-lts",
                "m5.large",
                List.of("database", "postgres", "private"),
                List.of(
                        new FirewallRule("allow-postgres", "tcp", 5432, "10.0.0.0/16", true),
                        new FirewallRule("allow-ssh", "tcp", 22, "10.0.0.0/8", true)),
                List.of(
                        new VolumeSpec("data-volume", 200, "/var/lib/postgresql/data", "gp3", true),
                        new VolumeSpec("wal-volume", 100, "/var/lib/postgresql/wal", "io2", true)),
                new AuditMetadata(
                        "data-platform",
                        "CHG-1088",
                        Instant.parse("2026-02-12T13:41:52Z"),
                        Instant.parse("2026-02-12T13:41:52Z"),
                        List.of("Initial PostgreSQL baseline")));
    }

    private static VmTemplate k8sWorkerBaseline() {
        return new VmTemplate(
                K8S_WORKER,
                "ubuntu-22.04-lts",
                "c5.xlarge",
                List.of("kubernetes", "worker", "private"),
                List.of(
                        new FirewallRule("allow-kubelet", "tcp", 10250, "10.0.0.0/16", true),
                        new FirewallRule("allow-node-port", "tcp", 30080, "10.0.0.0/16", true),
                        new FirewallRule("allow-ssh", "tcp", 22, "10.0.0.0/8", true)),
                List.of(new VolumeSpec("runtime-volume", 100, "/var/lib/containerd", "gp3", true)),
                new AuditMetadata(
                        "container-platform",
                        "CHG-1103",
                        Instant.parse("2026-02-14T09:07:43Z"),
                        Instant.parse("2026-02-14T09:07:43Z"),
                        List.of("Initial Kubernetes worker baseline")));
    }
}
