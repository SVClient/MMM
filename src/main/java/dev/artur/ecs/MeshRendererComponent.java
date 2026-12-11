package dev.artur.ecs;

import dev.artur.graphics.Mesh;
import dev.artur.graphics.PbrMaterial;

/**
 * Component binding a 3D mesh and PBR material to an entity for rendering.
 */
public final class MeshRendererComponent implements Component {

    private Mesh mesh;
    private PbrMaterial material;
    private boolean castShadow = true;
    private boolean receiveShadow = true;
    private boolean visible = true;

    public MeshRendererComponent(Mesh mesh, PbrMaterial material) {
        this.mesh = mesh;
        this.material = material;
    }

    public Mesh getMesh() {
        return mesh;
    }

    public MeshRendererComponent setMesh(Mesh mesh) {
        this.mesh = mesh;
        return this;
    }

    public PbrMaterial getMaterial() {
        return material;
    }

    public MeshRendererComponent setMaterial(PbrMaterial material) {
        this.material = material;
        return this;
    }

    public boolean isCastShadow() {
        return castShadow;
    }

    public MeshRendererComponent setCastShadow(boolean castShadow) {
        this.castShadow = castShadow;
        return this;
    }

    public boolean isReceiveShadow() {
        return receiveShadow;
    }

    public MeshRendererComponent setReceiveShadow(boolean receiveShadow) {
        this.receiveShadow = receiveShadow;
        return this;
    }

    public boolean isVisible() {
        return visible;
    }

    public MeshRendererComponent setVisible(boolean visible) {
        this.visible = visible;
        return this;
    }
}
