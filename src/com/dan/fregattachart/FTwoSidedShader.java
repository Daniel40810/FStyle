package com.dan.fregattachart;

import com.dan.rayphong.PhongShader;
import com.dan.rayphong.Rasterizer;
import com.dan.rayphong.Vec2;
import com.dan.rayphong.Vec3;

/**
 * Zweiseitige Beleuchtung für unendlich dünne Flächen (Segel, Banner, Flaggen).
 *
 * <p>Ein Segel ist eine einzelne Fläche: seine Vertex-Normalen zeigen nur nach einer
 * Seite. Blickt die Kamera auf die Rückseite, ist {@code N·L} negativ und der
 * {@link PhongShader} liefert nur noch Ambient — das Tuch wirkt schwarz. Dieser
 * Wrapper dreht die Normale vor dem Schattieren zur Kamera hin, wodurch beide Seiten
 * korrekt beleuchtet werden.</p>
 *
 * <p>Für geschlossene Körper ist der Wrapper wirkungslos (Rückseiten werden ohnehin
 * gecullt) und damit gefahrlos einsetzbar.</p>
 */
public final class FTwoSidedShader implements Rasterizer.FragmentShader {

    private final PhongShader delegate;
    private final Vec3 cameraPos;

    public FTwoSidedShader(PhongShader delegate, Vec3 cameraPos) {
        this.delegate = delegate;
        this.cameraPos = cameraPos;
    }

    private Vec3 facing(Vec3 worldPos, Vec3 worldNormal) {
        return worldNormal.dot(cameraPos.sub(worldPos)) < 0f ? worldNormal.negate() : worldNormal;
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal) {
        return delegate.shade(worldPos, facing(worldPos, worldNormal));
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv) {
        return delegate.shade(worldPos, facing(worldPos, worldNormal), uv);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent) {
        return delegate.shade(worldPos, facing(worldPos, worldNormal), uv, worldTangent);
    }

    @Override
    public int shade(Vec3 worldPos, Vec3 worldNormal, Vec2 uv, Vec3 worldTangent, Vec2 uvDx, Vec2 uvDy) {
        return delegate.shade(worldPos, facing(worldPos, worldNormal), uv, worldTangent, uvDx, uvDy);
    }
}
