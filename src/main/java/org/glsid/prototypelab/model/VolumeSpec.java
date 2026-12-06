package org.glsid.prototypelab.model;

import java.util.Objects;

/**
 * A block storage volume mounted into a VM template.
 */
public final class VolumeSpec implements Prototype<VolumeSpec> {

    private final String name;
    private int sizeGb;
    private final String mountPath;
    private final String storageClass;
    private boolean encrypted;

    public VolumeSpec(String name, int sizeGb, String mountPath, String storageClass, boolean encrypted) {
        this.name = ModelValidation.requireText(name, "name");
        validateSize(sizeGb);
        this.sizeGb = sizeGb;
        this.mountPath = ModelValidation.requireText(mountPath, "mountPath");
        this.storageClass = ModelValidation.requireText(storageClass, "storageClass");
        this.encrypted = encrypted;
    }

    @Override
    public VolumeSpec copy() {
        return new VolumeSpec(name, sizeGb, mountPath, storageClass, encrypted);
    }

    public String getName() {
        return name;
    }

    public int getSizeGb() {
        return sizeGb;
    }

    public String getMountPath() {
        return mountPath;
    }

    public String getStorageClass() {
        return storageClass;
    }

    public boolean isEncrypted() {
        return encrypted;
    }

    public void resize(int newSizeGb) {
        validateSize(newSizeGb);
        if (newSizeGb < sizeGb) {
            throw new IllegalArgumentException("volume size cannot be reduced below " + sizeGb + " GB");
        }
        this.sizeGb = newSizeGb;
    }

    public void setEncrypted(boolean encrypted) {
        this.encrypted = encrypted;
    }

    private static void validateSize(int sizeGb) {
        if (sizeGb <= 0) {
            throw new IllegalArgumentException("sizeGb must be greater than zero");
        }
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof VolumeSpec volume)) {
            return false;
        }
        return sizeGb == volume.sizeGb
                && encrypted == volume.encrypted
                && name.equals(volume.name)
                && mountPath.equals(volume.mountPath)
                && storageClass.equals(volume.storageClass);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, sizeGb, mountPath, storageClass, encrypted);
    }

    @Override
    public String toString() {
        return "VolumeSpec{name='%s', sizeGb=%d, mountPath='%s', storageClass='%s', encrypted=%s}"
                .formatted(name, sizeGb, mountPath, storageClass, encrypted);
    }
}
