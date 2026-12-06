# Prototype Pattern Lab

A runnable Java 17 and Maven example of the Prototype design pattern applied to cloud VM and environment provisioning templates.

## Domain Context

A platform team publishes baseline VM templates such as `ubuntu-web`, `postgres-db`, and `k8s-worker`. Provisioning a new environment starts from one of these baselines and applies environment-specific changes: a new hostname, additional tags, extra firewall rules, larger or additional volumes, and an audit trail for the change.

Each baseline contains nested mutable state: a tag list, firewall rule objects, volume specifications, and audit metadata with revision notes. This state is configuration for the provisioning system, not incidental data.

## The Problem

A naive implementation usually shares part of that state. A copy constructor that only copies the top-level template leaves the nested lists and objects pointing at the same instances:

```java
VmTemplate clone = new VmTemplate(baseline); // shallow copy
clone.getFirewallRules().get(0).disable();
// The baseline now has a disabled firewall rule.
```

Copying the lists but not their elements creates the same leak. The result is configuration drift: one environment's change silently alters the shared baseline or another environment's clone. Rebuilding every template field by field avoids sharing but duplicates provisioning logic and makes it easy to forget a nested part of the graph.

## How the Prototype Pattern Solves It

`Prototype<T>` defines a single `copy()` operation. Every mutable part of the template graph implements it, and `VmTemplate.copy()` rebuilds the complete graph: a new tag list, new `FirewallRule` objects, new `VolumeSpec` objects, and a new `AuditMetadata` object with copied revision notes. The copy is deep at every level, so post-clone customization cannot affect the source template.

`TemplateRegistry` owns one private baseline per name. `register` stores a copy, and `get` returns another copy. Callers never receive a registry-owned object, so they cannot mutate the catalog. Registration and lookup stay one-line operations while the deep-copy logic remains inside the model instead of being scattered through client code.

## Project Structure

```text
prototype-pattern-lab/
├── pom.xml
├── README.md
├── LICENSE
├── docs/
│   └── class-diagram.mmd
├── src/main/java/org/glsid/prototypelab/
│   ├── model/
│   │   ├── Prototype.java
│   │   ├── VmTemplate.java
│   │   ├── FirewallRule.java
│   │   ├── VolumeSpec.java
│   │   ├── AuditMetadata.java
│   │   └── ModelValidation.java
│   ├── registry/
│   │   └── TemplateRegistry.java
│   └── runner/
│       └── LabRunner.java
└── src/test/java/org/glsid/prototypelab/
    ├── model/
    │   └── VmTemplateTest.java
    └── registry/
        └── TemplateRegistryTest.java
```

## Class Diagram

The diagram below shows the `Prototype` realization on each model type, the composition between `VmTemplate` and its nested configuration objects, and the registry's role as the owner of baseline prototypes.

```mermaid
classDiagram
    direction LR

    class Prototype~T~ {
        <<interface>>
        +copy() T
    }

    class VmTemplate {
        -String name
        -String baseImage
        -String instanceType
        -List~String~ tags
        -List~FirewallRule~ firewallRules
        -List~VolumeSpec~ volumes
        -AuditMetadata auditMetadata
        +VmTemplate(name, baseImage, instanceType, tags, firewallRules, volumes, auditMetadata)
        +copy() VmTemplate
        +rename(String newName) void
        +setInstanceType(String instanceType) void
        +addTag(String tag) void
        +addFirewallRule(FirewallRule rule) void
        +addVolume(VolumeSpec volume) void
        +recordRevision(String note, Instant timestamp) void
        +getTotalStorageGb() int
    }

    class FirewallRule {
        -String name
        -String protocol
        -int port
        -String sourceCidr
        -boolean enabled
        +copy() FirewallRule
        +setPort(int port) void
        +setSourceCidr(String sourceCidr) void
        +enable() void
        +disable() void
    }

    class VolumeSpec {
        -String name
        -int sizeGb
        -String mountPath
        -String storageClass
        -boolean encrypted
        +copy() VolumeSpec
        +resize(int newSizeGb) void
        +setEncrypted(boolean encrypted) void
    }

    class AuditMetadata {
        -String owner
        -String changeTicket
        -Instant createdAt
        -Instant lastModifiedAt
        -List~String~ revisionNotes
        +copy() AuditMetadata
        +assignChangeTicket(String changeTicket) void
        +recordRevision(String note, Instant timestamp) void
    }

    class TemplateRegistry {
        -Map~String,VmTemplate~ baselines
        +TemplateRegistry()
        +register(String name, VmTemplate baseline) void
        +get(String name) VmTemplate
        +contains(String name) boolean
        +names() Set~String~
        +size() int
    }

    class LabRunner {
        +main(String[] args) void
    }

    Prototype <|.. VmTemplate
    Prototype <|.. FirewallRule
    Prototype <|.. VolumeSpec
    Prototype <|.. AuditMetadata

    VmTemplate *-- "0..*" FirewallRule : contains
    VmTemplate *-- "0..*" VolumeSpec : mounts
    VmTemplate *-- "1" AuditMetadata : tracks

    TemplateRegistry o-- "3" VmTemplate : stores baselines
    LabRunner ..> TemplateRegistry : creates and queries
    LabRunner ..> VmTemplate : clones and customizes
```

## Build, Test, and Run

Requirements: JDK 17 or newer and Maven 3.8 or newer.

```bash
# Compile, run the JUnit 5 suite, and package the executable jar
mvn clean verify

# Run only the tests
mvn test

# Run the demonstration
java -jar target/prototype-pattern-lab-1.0.0.jar
```

The demo prints the three registered baselines, clones `ubuntu-web`, customizes the clone, and then looks the baseline up again to prove that the nested rules, volumes, tags, and audit notes were not modified.

## Test Coverage

`VmTemplateTest` verifies that copies are equal but independent, including nested firewall rules, volumes, and audit revision notes. It also checks that the constructor defensively copies mutable inputs. `TemplateRegistryTest` verifies default lookups, repeated independent clones, defensive registration, unknown-name handling, and name validation.

## License

Released under the MIT License. See [LICENSE](LICENSE) for the full text.
