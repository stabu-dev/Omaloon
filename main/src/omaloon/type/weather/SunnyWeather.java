package omaloon.type.weather;

import arc.*;
import arc.graphics.*;
import arc.graphics.Texture.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.scene.ui.layout.*;
import arc.util.*;
import mindustry.gen.*;
import mindustry.type.*;
import omaloon.graphics.*;

import static mindustry.Vars.*;

public class SunnyWeather extends Weather{
    private static final Rand rand = new Rand();
    private static final float moteSpacing = 40f;
    private static final Blending premultipliedAdditive = new Blending(Gl.one, Gl.one, Gl.one, Gl.oneMinusSrcAlpha);

    public Color noonColor = Color.valueOf("fff4c9"), dawnColor = Color.valueOf("ff9466");
    /** World area per ray at noon, in world units squared. */
    public float rayDensity = 120000f;
    public float raySize = 1024f, rayAlpha = 0.35f, glintAlpha = 0.5f;
    /** Ray length multiplier at sunrise and sunset. */
    public float dawnLength = 1.8f;
    /** Sun distance from the ray area center, in ray area sizes. */
    public float sunDistance = 1.75f;
    /** Sun tilt at sunrise and sunset, in degrees. Must be below 60. */
    public float sunArc = 50f;
    /** Sun hour angle without a day cycle, in degrees. */
    public float fixedHour = -40f;
    /** Ray lifetime in ticks. */
    public float rayLifetime = 2000f;
    /** Ray fade distance above the screen top, in world units. */
    public float topFade = 80f;
    /** Chance of a ray being a flare. */
    public float flareChance = 0.05f;

    /** Premultiplied ray frames. */
    public TextureRegion[] rays = new TextureRegion[5];
    /** Ray sheet pixels for mote lighting. */
    private Pixmap sheet;

    private final Vec2 sun = new Vec2();
    private final Color light = new Color();
    /** Sun hour angle in degrees and sine of its elevation. */
    private float hour, elevation;

    public SunnyWeather(String name){
        super(name);
    }

    @Override
    public void load(){
        super.load();

        sheet = new Pixmap(tree.get("textures/rays.png"));
        Texture texture = new Texture(sheet);
        texture.setFilter(TextureFilter.linear);

        int size = sheet.height / 2;
        for(int i = 0; i < rays.length; i++){
            rays[i] = new TextureRegion(texture, i % 3 * size, i / 3 * size, size, size);
        }
    }

    @Override
    public void drawOver(WeatherState state){
        updateSun();
        float alpha = state.opacity * opacityMultiplier * renderer.weatherAlpha * Interp.smooth.apply(Mathf.curve(elevation, 0f, 0.25f));
        if(alpha < 0.01f) return;

        float width = world.unitWidth(), height = world.unitHeight(), margin = raySize * dawnLength;
        sun.trns(90f + Mathf.clamp(hour / 90f, -1f, 1f) * sunArc, sunDistance * Math.max(width + margin * 2f, height + margin)).add(width / 2f, (height + margin) / 2f);
        light.set(dawnColor).lerp(noonColor, Mathf.curve(elevation, 0f, 0.7f));

        OlShaders.glints.color.set(light).a(alpha * glintAlpha);
        Draw.flush();
        Blending.additive.apply();
        Draw.blit(OlShaders.glints);

        float top = Core.camera.bounds(Tmp.r1).y + Tmp.r1.height, zoomFade = Mathf.clamp(Mathf.sqrt(Scl.scl(4f) / renderer.getDisplayScale()));
        float stretch = Mathf.lerp(dawnLength, 1f, elevation), glow = (1f - elevation) * 0.4f;

        int count = (int)((width + margin * 2f) * (height + margin) / rayDensity * state.intensity);
        for(int i = 0; i < count; i++){
            float progress = Time.time / rayLifetime + Mathf.randomSeed(i), life = progress % 1f;
            rand.setSeed(Pack.longInt(i, (int)progress));
            float rayWidth = raySize * rand.random(0.7f, 1.3f), rayHeight = rayWidth * stretch;
            float x = rand.random(-margin, width + margin), y = rand.random(height + margin), share = rand.random(1f);
            boolean flare = rand.chance(flareChance);
            float shine = flare ? 1f : rand.random(0.6f, 1f), glare = Mathf.curve(shine, 0.85f, 1f) * 0.8f;
            float opacity = alpha * zoomFade * rayAlpha * shine * Mathf.clamp((y - top) / topFade) * Mathf.clamp((1f / (stretch * stretch) - share) * 10f + 1f) * Mathf.slope(life);

            float scale = 1f + rayHeight / (sun.y - y), bottomX = sun.x + (x - sun.x) * scale, reach = rayWidth * scale * 0.8f + 56f;
            if(opacity < 0.01f || !Intersector.intersectRectangles(Tmp.r2.set(Math.min(x, bottomX) - reach, y - rayHeight, Math.abs(x - bottomX) + reach * 2f, rayHeight), Tmp.r1, Tmp.r3)) continue;

            float center = x + rand.range(80f) * (life - 0.5f), morph = life * 4f, mix = Interp.smooth.apply(Mathf.curve(morph % 1f, 0.5f));
            int shift = rand.random(1, rays.length - 1), from = (rand.random(rays.length - 1) + (int)morph * shift) % rays.length, to = (from + shift) % rays.length;
            float fromAlpha = opacity * (1f - mix), toAlpha = opacity * mix;

            drawRay(rays[from], flare, center, y, rayWidth, rayHeight, fromAlpha, glare, glow);
            drawRay(rays[to], flare, center, y, rayWidth, rayHeight, toAlpha, glare, glow);
            drawMotes(center, y, rayWidth, rayHeight, rays[from], fromAlpha, rays[to], toAlpha);
        }

        blend(Blending.normal);
        Draw.reset();
    }

    private void updateSun(){
        Sector sector = state.getSector();
        if(sector == null || !sector.planet.updateLighting || sector.preset != null && sector.preset.noLighting){
            elevation = Mathf.cosDeg(hour = fixedHour);
            return;
        }

        Vec3 normal = Tmp.v31.set(sector.tile.v).rotate(Vec3.Y, -sector.planet.getRotation()).nor();
        Vec3 sunDir = Tmp.v32.set(sector.planet.solarSystem.position).sub(sector.planet.position).nor();
        hour = Mathf.mod(Angles.angle(sunDir.x, sunDir.z) - Angles.angle(normal.x, normal.z) + 180f, 360f) - 180f;
        elevation = normal.dot(sunDir);
    }

    private void drawRay(TextureRegion region, boolean flare, float x, float y, float width, float height, float alpha, float glare, float glow){
        if(flare){
            blend(Blending.normal);
            quad(region, x, y, width, height, alpha, false);
        }
        blend(flare ? Blending.additive : premultipliedAdditive);
        quad(region, x, y, width, height, alpha * (flare ? glare : 1f + glare), !flare);
        quad(region, x, y, width * 1.6f, height, alpha * glow, !flare);
    }

    /** Draws a ray frame as a trapezoid converging in the sun. */
    private void quad(TextureRegion region, float x, float y, float width, float height, float alpha, boolean premultiplied){
        if(alpha <= 0f) return;

        float scale = 1f + height / (sun.y - y), bottomX = sun.x + (x - sun.x) * scale, top = width / 2f, bottom = top * scale;
        Tmp.c1.set(light).a(Math.min(alpha, 1f));
        float color = (premultiplied ? Tmp.c1.premultiplyAlpha() : Tmp.c1).toFloatBits();
        Fill.quad(region, x - top, y, color, bottomX - bottom, y - height, color, bottomX + bottom, y - height, color, x + top, y, color);
    }

    private void drawMotes(float x, float y, float width, float height, TextureRegion from, float fromAlpha, TextureRegion to, float toAlpha){
        int minX = Mathf.floor(Tmp.r3.x / moteSpacing), maxX = Mathf.floor((Tmp.r3.x + Tmp.r3.width) / moteSpacing);
        int minY = Mathf.floor(Tmp.r3.y / moteSpacing), maxY = Mathf.floor((Tmp.r3.y + Tmp.r3.height) / moteSpacing);
        blend(Blending.normal);

        for(int gx = minX; gx <= maxX; gx++){
            for(int gy = minY; gy <= maxY; gy++){
                rand.setSeed(Pack.longInt(gx, gy));
                if(!rand.chance(0.6f)) continue;

                float phase = rand.random(1000f), mx = (gx + rand.random(1f)) * moteSpacing + Mathf.sin(Time.time + phase, 240f, 1.5f), my = (gy + rand.random(1f)) * moteSpacing + Mathf.cos(Time.time + phase, 310f, 1.5f);
                float lit = mask(from, x, y, width, height, mx, my) * fromAlpha + mask(to, x, y, width, height, mx, my) * toAlpha;
                float a = lit * Mathf.sqr(rand.random(0.3f, 1f)) * (0.3f + Mathf.absin(Time.time + phase, rand.random(30f, 80f), 0.7f)) * 2f;
                if(a < 0.01f) continue;

                Draw.color(light, Mathf.clamp(a));
                Fill.circle(mx, my, rand.random(0.5f, 0.9f));
            }
        }
    }

    /** @return ray frame alpha at a world position. */
    private float mask(TextureRegion region, float x, float y, float width, float height, float wx, float wy){
        float scale = 1f + (y - wy) / (sun.y - y);
        float u = (wx - sun.x - (x - sun.x) * scale) / (width * scale) + 0.5f, v = (y - wy) / height;
        return u < 0f || v < 0f || u >= 1f || v >= 1f ? 0f : sheet.getA(region.getX() + (int)(u * region.width), region.getY() + (int)(v * region.height)) / 255f;
    }

    private static void blend(Blending blending){
        if(Draw.getBlend() == blending) return;
        Draw.flush();
        Draw.blend(blending);
    }
}
