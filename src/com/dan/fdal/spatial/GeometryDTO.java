package com.dan.fdal.spatial;

import java.time.LocalDateTime;

/**
 * Unveraenderliches DTO fuer eine F3D_GEOMETRY-Zeile.
 * <p>
 * {@code gid} ist {@code null} fuer eine noch nicht gespeicherte Geometrie
 * (siehe {@link #newGeometry(String, String, Point3D[], MeshData)}).
 * <p>
 * {@code mesh} kann {@code null} sein, wenn nur Rohpunkte vorliegen (noch
 * nicht trianguliert) oder wenn dieses DTO aus {@code listAllMeta()} stammt
 * (dort werden Vertices/Mesh bewusst nicht geladen, siehe GeometryDAO).
 */
public final class GeometryDTO {

    private final Long gid;
    private final String name;
    private final String description;
    private final Point3D[] vertices;
    private final MeshData mesh;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public GeometryDTO(Long gid, String name, String description, Point3D[] vertices,
                        MeshData mesh, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.gid = gid;
        this.name = name;
        this.description = description;
        this.vertices = vertices == null ? new Point3D[0] : vertices;
        this.mesh = mesh;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** Factory fuer eine neue, noch nicht gespeicherte Geometrie (gid wird von der DB vergeben). */
    public static GeometryDTO newGeometry(String name, String description, Point3D[] vertices, MeshData mesh) {
        return new GeometryDTO(null, name, description, vertices, mesh, null, null);
    }

    /** Liefert eine Kopie dieses DTOs mit neuer gid (nach erfolgreichem INSERT). */
    public GeometryDTO withGid(long newGid) {
        return new GeometryDTO(newGid, name, description, vertices, mesh, createdAt, updatedAt);
    }

    public Long getGid() {
        return gid;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Point3D[] getVertices() {
        return vertices;
    }

    public MeshData getMesh() {
        return mesh;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public int getVertexCount() {
        return vertices.length;
    }

    @Override
    public String toString() {
        return "GeometryDTO{gid=" + gid + ", name=" + name + ", vertices=" + vertices.length
                + ", mesh=" + (mesh == null ? "null" : mesh.getTriangleCount() + " Dreiecke") + "}";
    }
}
