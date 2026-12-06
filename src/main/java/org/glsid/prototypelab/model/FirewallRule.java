package org.glsid.prototypelab.model;

import java.util.Locale;
import java.util.Objects;

/**
 * A single inbound firewall rule attached to a VM template.
 */
public final class FirewallRule implements Prototype<FirewallRule> {

    private final String name;
    private final String protocol;
    private int port;
    private String sourceCidr;
    private boolean enabled;

    public FirewallRule(String name, String protocol, int port, String sourceCidr, boolean enabled) {
        this.name = ModelValidation.requireText(name, "name");
        this.protocol = ModelValidation.requireText(protocol, "protocol").toLowerCase(Locale.ROOT);
        validatePort(port);
        this.port = port;
        this.sourceCidr = ModelValidation.requireText(sourceCidr, "sourceCidr");
        this.enabled = enabled;
    }

    @Override
    public FirewallRule copy() {
        return new FirewallRule(name, protocol, port, sourceCidr, enabled);
    }

    public String getName() {
        return name;
    }

    public String getProtocol() {
        return protocol;
    }

    public int getPort() {
        return port;
    }

    public String getSourceCidr() {
        return sourceCidr;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setPort(int port) {
        validatePort(port);
        this.port = port;
    }

    public void setSourceCidr(String sourceCidr) {
        this.sourceCidr = ModelValidation.requireText(sourceCidr, "sourceCidr");
    }

    public void enable() {
        this.enabled = true;
    }

    public void disable() {
        this.enabled = false;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    private static void validatePort(int port) {
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("port must be between 1 and 65535");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FirewallRule rule)) {
            return false;
        }
        return port == rule.port
                && enabled == rule.enabled
                && name.equals(rule.name)
                && protocol.equals(rule.protocol)
                && sourceCidr.equals(rule.sourceCidr);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, protocol, port, sourceCidr, enabled);
    }

    @Override
    public String toString() {
        return "FirewallRule{name='%s', protocol='%s', port=%d, sourceCidr='%s', enabled=%s}"
                .formatted(name, protocol, port, sourceCidr, enabled);
    }
}
