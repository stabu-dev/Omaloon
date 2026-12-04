package omaloon.content;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.math.geom.*;
import arc.struct.*;
import arc.util.*;
import mindustry.*;
import mindustry.content.*;
import mindustry.entities.*;
import mindustry.entities.bullet.*;
import mindustry.entities.effect.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import omaloon.entities.*;
import omaloon.entities.bullet.FallingRockBulletType.*;
import omaloon.gen.PatternTileBlockc.*;
import omaloon.graphics.*;
import omaloon.graphics.BlastRenderer.*;
import omaloon.graphics.OlDraw.*;
import omaloon.math.*;
import omaloon.world.*;
import omaloon.world.NuclearBlasts.*;
import omaloon.world.blocks.environment.customsshapeproop.*;
import omaloon.world.blocks.storage.LandingCapsuleBlock.*;

import static arc.graphics.g2d.Draw.*;
import static arc.math.Angles.randLenVectors;

public class OlFx{
    public static final Rand rand = new Rand();
    public static final Vec2 vec = new Vec2();
    private static final Color compositeDust = Color.valueOf("7545D5").cpy().lerp(Pal.stoneGray, 0.45f);
    private static final Color blastWhite = Color.valueOf("fffaf2"), blastOrange = Color.valueOf("ffa052"), blastEmber = Color.valueOf("a6502b");
    private static final float mushroomPeriod = 280f;

    public static final Effect
    breakShapedProp = new Effect(23, e -> {
        if(!(e.data instanceof MultiPropGroup group)) return;

        float scl = Math.max(e.rotation, 1);
        color(Tmp.c1.set(e.color).mul(1.1f));

        for(Tile tile : group.group){
            randLenVectors(e.id + tile.pos(), 2, 19f * e.finpow() * scl, (x, y) -> {
                float wx = tile.worldx() + x;
                float wy = tile.worldy() + y;
                Fill.circle(wx, wy, e.fout() * 3.5f * scl + 0.3f);
            });
        }
    }).layer(Layer.debris),

    collectorShoot = new Effect(30f, e -> {
        Draw.color(e.color);
        Lines.stroke(e.fout() * 2f);
        Lines.circle(e.x, e.y, e.finpow() * 12f);

        rand.setSeed(e.id);
        for(int i = 0; i < 4; i++){
            float size = rand.random(0.4f, 1f) * e.fout();
            float length = size * 3f;
            float rot = e.rotation + rand.range(25f);
            vec.trns(rot, e.finpow() * 24f * rand.random(0.5f, 1f));

            float cx = e.x + vec.x;
            float cy = e.y + vec.y;

            Draw.alpha(e.fout());
            Fill.rect(cx, cy, length, size);
            float hLength = (length - size) / 2f;
            if(hLength > 0){
                Fill.rect(cx, cy + (size + hLength) / 2f, size, hLength);
                Fill.rect(cx, cy - (size + hLength) / 2f, size, hLength);
            }
        }
    }),

    collectorWaves = new Effect(300, e -> {
        OlDraw.pillarEffect(e);
        Draw.color(e.color);

        rand.setSeed(e.id + 8);
        for(int i = 0; i < 6; i++){
            int finalI = i;
            float expansion = Interp.pow2Out.apply(Math.min(e.time / 40f, 1f));
            Angles.randLenVectors(e.id + i, 6, e.rotation * expansion, (x, y) -> {
                float delay = rand.random(60f);
                float life = rand.random(20f, 50f);
                float size = rand.random(0.3f, 1.5f);

                float localTime = (e.time + delay) % 60f;
                if(localTime < life){
                    float localFin = localTime / life;
                    float localFslope = Math.min(localFin, 1f - localFin) * 2f;
                    float globalFade = Math.min(e.time / 30f, 1f);

                    Draw.alpha(Interp.smooth.apply(localFslope) * Interp.exp5.apply(e.fslope()) * globalFade);
                    Physics.parallax(vec.set(e.x + x, e.y + y), (finalI + 1) / 6f * e.finpowdown());

                    float length = size * 3f;
                    if(!OlDraw.effectVisible(vec.x, vec.y, length * 0.6f, Float.floatToIntBits(delay) + finalI * 31)) return;

                    Fill.rect(vec.x, vec.y, length, size);
                    float hLength = (length - size) / 2f;
                    if(hLength > 0){
                        Fill.rect(vec.x, vec.y + (size + hLength) / 2f, size, hLength);
                        Fill.rect(vec.x, vec.y - (size + hLength) / 2f, size, hLength);
                    }
                }
            });
        }
        Draw.blend();
    }),

    collectorHit = new Effect(40f, e -> {
        OlDraw.pillarEffect(e);
        Draw.color(e.color);
        Lines.stroke(e.fout() * 2f);
        Lines.circle(e.x, e.y, e.finpow() * e.rotation);

        rand.setSeed(e.id);
        for(int i = 0; i < 7; i++){
            float size = rand.random(0.5f, 1.2f) * e.fout();
            float length = size * 3f;
            float rot = rand.random(360f);
            vec.trns(rot, e.finpow() * e.rotation * rand.random(0.3f, 1.1f));

            float cx = e.x + vec.x;
            float cy = e.y + vec.y;

            Draw.alpha(e.fout());
            if(!OlDraw.effectVisible(cx, cy, length * 0.6f, i)) continue;
            Fill.rect(cx, cy, length, size);
            float hLength = (length - size) / 2f;
            if(hLength > 0){
                Fill.rect(cx, cy + (size + hLength) / 2f, size, hLength);
                Fill.rect(cx, cy - (size + hLength) / 2f, size, hLength);
            }
        }
        Draw.blend();
    }),

    compositePressCraft = new Effect(45f, e -> {
        PatternTileBuildc group = null;
        for(int i = -1; i < 4; i++){
            float wx = i < 0 ? e.x : e.x + Geometry.d4[i].x * Vars.tilesize;
            float wy = i < 0 ? e.y : e.y + Geometry.d4[i].y * Vars.tilesize;
            Building found = Vars.world.buildWorld(wx, wy);
            if(found instanceof PatternTileBuildc b && b.patternAnchor() instanceof PatternTileBuildc a){
                group = a;
                break;
            }
        }

        float minX = e.x - 4f, maxX = e.x + 4f, minY = e.y - 4f, maxY = e.y + 4f;
        int tiles = 1;
        if(group != null){
            tiles = 0;
            for(Building m : group.group()){
                if(m == null || !m.isValid()) continue;
                minX = Math.min(minX, m.x - 4f);
                maxX = Math.max(maxX, m.x + 4f);
                minY = Math.min(minY, m.y - 4f);
                maxY = Math.max(maxY, m.y + 4f);
                tiles++;
            }
            if(tiles == 0) tiles = 1;
        }

        Draw.color(compositeDust);

        rand.setSeed(e.id);
        for(int i = 0; i < tiles * 4; i++){
            float px = rand.random(minX, maxX);
            float py = rand.random(minY, maxY);
            float ang = Mathf.angle(px - e.x, py - e.y);
            float len = rand.random(4f);

            e.scaled(e.lifetime * rand.random(0.5f, 1f), s -> {
                vec.trns(ang, len * s.finpow());
                Fill.square(px + vec.x, py + vec.y, 2f * s.fout() + 0.2f, 45f);
            });
        }
    }),

    drillHammerHit = new Effect(80f, e -> {
        color(e.color, Color.gray, e.fin());
        alpha(0.6f);
        Draw.z(Layer.block);

        rand.setSeed(e.id);
        for(int i = 0; i < 3; i++){
            float len = rand.random(6f), rot = rand.range(40f) + e.rotation;

            e.scaled(e.lifetime * rand.random(0.3f, 1f), e2 -> {
                vec.trns(rot, len * e2.finpow());

                Fill.square(e2.x + vec.x, e2.y + vec.y, 1.5f * e2.fslope() + 0.2f, 45);
            });
        }
    }),

    dynamicHailWave = new Effect(22, e -> {
        Tile tile = Vars.world.tileWorld(e.x, e.y);
        Color color = e.color;
        if(tile != null && tile.floor().isLiquid){
            color = tile.floor().mapColor;
        }

        Draw.color(color, 0.7f);
        Lines.stroke(e.fout() * 2f);
        Lines.circle(e.x, e.y, 4f + e.finpow() * e.rotation);
    }),

    fellStone = new Effect(120f, e -> {
        if(!(e.data instanceof RockData data)) return;

        rand.setSeed(e.id);
        vec.trns(rand.random(360f), data.bullet.lifetime / 2f + rand.random(data.bullet.lifetime));

        Tile startTile = Vars.world.tileWorld(e.x, e.y);
        boolean startLiquid = startTile != null && startTile.floor().isLiquid;
        Tile endTile = Vars.world.tileWorld(e.x + vec.x, e.y + vec.y);
        float hitFactor = 1f;

        if(!startLiquid){
            for(int i = 1; i <= 10; i++){
                float f = i / 10f;
                Tile t = Vars.world.tileWorld(e.x + vec.x * f, e.y + vec.y * f);
                if(t != null && t.floor().isLiquid){
                    hitFactor = f;
                    endTile = t;
                    break;
                }
            }
        }else{
            hitFactor = 0f;
            endTile = startTile;
        }

        float curFin = e.finpow();
        boolean sunken = endTile != null && curFin >= hitFactor;
        float finalPos = Math.min(curFin, hitFactor);

        float x = e.x + (vec.x * finalPos);
        float y = e.y + (vec.y * finalPos);
        float rot = vec.angle();

        if(sunken){
            Draw.z(Layer.debris);
            Draw.color(e.color);

            float sinkTime = (hitFactor >= 0.999f) ? 0f : (curFin - hitFactor) / (1f - hitFactor);

            boolean deep = !endTile.floor().shallow;

            Draw.mixcol(endTile.floor().mapColor, 0.2f + 0.6f * sinkTime);
            Draw.alpha(e.fout());

            float sinkY = deep ? (-Interp.pow2In.apply(sinkTime) * 8f) : Math.max(-Interp.pow2In.apply(sinkTime) * 8f, -3f);

            Draw.rect(data.region, x, y + sinkY, rot);
            Draw.mixcol();
        }else{
            float scl = Interp.bounceIn.apply(e.fout() - 0.3f);

            Draw.z(Layer.power + 0.1f);
            Draw.mixcol(Pal.shadow, 1f);
            Draw.alpha(Math.min(e.fout(), Pal.shadow.a));
            Draw.rect(data.region, x, y, rot);
            Draw.mixcol();

            Draw.z(Layer.power + 0.2f);
            Draw.color(e.color);
            Draw.alpha(e.fout());
            Draw.rect(data.region, x, y + (scl * data.bullet.lifetime / 2f), rot);
        }
    }),

    glacied = new Effect(80f, e -> {
        color(OlStatusEffects.glacied.color);
        alpha(Mathf.clamp(e.fin() * 2f));

        Fill.circle(e.x, e.y, e.fout());
    }),

    hailStoneSplashSmall = new Effect(50f, e -> {
        Tile tile = Vars.world.tileWorld(e.x, e.y);
        if(tile == null || !tile.floor().isLiquid) return;

        boolean deep = !tile.floor().shallow;
        Color fluidCol = tile.floor().mapColor;
        Color sprayCol = Tmp.c1.set(fluidCol).mul(1.2f);

        float intensity = deep ? 1f : 1.4f;

        Draw.z(Layer.debris);

        Draw.color(fluidCol);
        Lines.stroke(e.fout() * 1.2f);
        Lines.circle(e.x, e.y, (2f + e.finpow() * 12f) * intensity);

        rand.setSeed(e.id);
        int crownPoints = deep ? 4 : 7;
        for(int i = 0; i < crownPoints; i++){
            float ang = rand.random(360f);
            float len = rand.random(2f, 6f) * intensity;
            Tmp.v1.trns(ang, (1f + e.finpow() * 3f) * intensity);
            Drawf.tri(e.x + Tmp.v1.x, e.y + Tmp.v1.y, 2f * e.fout() * intensity, len * e.fout(), ang);
        }

        Draw.color(sprayCol);
        int dropCount = deep ? 6 : 10;
        for(int i = 0; i < dropCount; i++){
            rand.setSeed(e.id + i);
            float angle = rand.random(360f);
            float dist = rand.random(10f, 30f) * intensity;
            float peakH = rand.random(8f, 16f) * (deep ? 1.2f : 0.7f);
            float lifeScl = rand.random(0.6f, 1f);

            float curFin = Math.min(e.fin() / lifeScl, 1f);
            if(curFin >= 1f) continue;

            float fout = 1f - curFin;
            Tmp.v1.trns(angle, dist * curFin);
            float z = Mathf.sin(curFin * Mathf.PI) * peakH;

            Fill.circle(e.x + Tmp.v1.x, e.y + Tmp.v1.y + z, (fout + 0.1f) * intensity);
        }
    }),

    hailStoneImpact = new Effect(80f, e -> {
        Tile tile = Vars.world.tileWorld(e.x, e.y);
        boolean liquid = tile != null && tile.floor().isLiquid;

        if(liquid){
            boolean deep = !tile.floor().shallow;
            Color fluidCol = tile.floor().mapColor;
            Color sprayCol = Tmp.c1.set(fluidCol).mul(1.2f);

            float intensity = deep ? 1f : 1.7f;

            Draw.z(Layer.debris);

            Draw.color(fluidCol);
            Lines.stroke(e.fout() * 1.5f);
            Lines.circle(e.x, e.y, (4f + e.finpow() * 20f) * (deep ? 1f : 1.4f));

            rand.setSeed(e.id);
            int crownPoints = deep ? 6 : 11;
            for(int i = 0; i < crownPoints; i++){
                float ang = rand.random(360f);
                float len = rand.random(4f, 12f) * intensity;
                Tmp.v1.trns(ang, (2f + e.finpow() * 6f) * intensity);
                Drawf.tri(e.x + Tmp.v1.x, e.y + Tmp.v1.y, 3f * e.fout() * intensity, len * e.fout(), ang);
            }

            Draw.color(sprayCol);
            int dropCount = deep ? 12 : 26;
            for(int i = 0; i < dropCount; i++){
                rand.setSeed(e.id + i + 1);
                float angle = rand.random(360f);
                float dist = rand.random(20f, 60f) * intensity;
                float peakH = rand.random(20f, 40f) * (deep ? 1.3f : 0.6f) * intensity;
                float lifeScl = rand.random(0.6f, 1f);

                float curFin = Math.min(e.fin() / lifeScl, 1f);
                if(curFin >= 1f) continue;

                float fout = 1f - curFin;
                Tmp.v1.trns(angle, dist * curFin);
                float z = Mathf.sin(curFin * Mathf.PI) * peakH;

                Fill.circle(e.x + Tmp.v1.x, e.y + Tmp.v1.y + z, (1.2f * fout + 0.2f) * intensity);
            }

        }else{
            Color waveColor = Color.lightGray;
            Color smokeColor = Color.gray;

            Draw.z(Layer.power);
            Draw.color(waveColor);
            Lines.stroke(e.fout() * 2.5f);
            Lines.circle(e.x, e.y, e.finpow() * 24f);

            Draw.z(Layer.effect);

            Draw.color(Color.white, e.color, e.fin());
            rand.setSeed(e.id);
            for(int i = 0; i < 8; i++){
                float ang = rand.random(360f);
                float len = rand.random(6f, 14f);
                Tmp.v1.trns(ang, e.finpow() * 18f);
                Drawf.tri(e.x + Tmp.v1.x, e.y + Tmp.v1.y, 4f * e.fout(), len * e.fout(), ang);
            }

            Draw.color(smokeColor);
            randLenVectors(e.id, 7, 3f + 22f * e.finpow(), (x, y) -> {
                Fill.circle(e.x + x, e.y + y, e.fout() * 3.5f + 0.5f);
            });

            Draw.color(e.color, smokeColor, e.fin());
            Lines.stroke(2f * e.fout());
            randLenVectors(e.id + 1, 10, 2f + 28f * e.finpow(), (x, y) -> {
                Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 2f + e.fout() * 4f);
            });

            if(e.time <= 1f) Effect.shake(2f, 2f, e.x, e.y);
        }
    }),

    hitSage = new Effect(120f, e -> {
        OlDraw.pillarEffect(e);
        rand.setSeed(e.id);
        Draw.color(e.color, 0.7f);
        Angles.randLenVectors(e.id, 10, 32f * Interp.pow5Out.apply(Mathf.clamp(e.fin() * 2f)), (x, y) -> {
            float size = rand.random(3f, 7f);
            OlDraw.effectCircle(e.x + x, e.y + y, e.foutpowdown() * size, Float.floatToIntBits(size));
        });
        Draw.blend();
    }),

    lightPillar = new Effect(180f, OlDraw::lightPillar),

    lumenCarcass = new Effect(60f, e -> {
        TextureRegion region = OlUnitTypes.lumen.fullIcon;

        rand.setSeed(e.id);
        Draw.alpha(e.foutpowdown());
        for(int i : Mathf.signs){
            Tmp.tr1.set(region);
            Tmp.tr1.setX(region.getX() + (i + 1f) / 2f * region.width / 2f);
            Tmp.tr1.setWidth(region.width / 2f);
            vec.trns(e.rotation - 90f, region.width / 16f * i + i * rand.random(20f, 50f) * e.finpow(), rand.range(16f) * e.finpow());
            Draw.rect(Tmp.tr1, e.x + vec.x, e.y + vec.y, e.rotation - 90f + rand.random(720f) * e.finpow() * -i);
        }
    }).layer(Layer.flyingUnitLow),

    lumenSplash = new Effect(280f, e -> {
        Liquid liquid = Liquids.water;
        for(Liquid li : Vars.content.liquids()){
            if(li.color.rgb888() == e.color.rgb888()){
                liquid = li;
                break;
            }
        }
        if(liquid == Liquids.water){
            if(e.data instanceof Bullet b && b.type instanceof LiquidBulletType l){
                liquid = l.liquid;
            }else if(e.data instanceof Liquid li){
                liquid = li;
            }
        }

        Color fluidCol = liquid.color;
        Color sprayCol = Tmp.c1.set(fluidCol).mul(1.2f);
        float radius = e.rotation;

        rand.setSeed(e.id);
        int poolCircles = 5;
        for(int i = 0; i < poolCircles; i++){
            float ang = rand.random(360f);
            float dist = rand.random(radius * 0.2f, radius * 1.2f);
            float amount = (Puddles.maxLiquid / 1.5f) * rand.random(0.4f, 1f) * e.fout();
            if(amount <= 0.01f) continue;

            Tmp.v1.trns(ang, dist);
            Puddle puddle = Puddle.create();
            puddle.id = e.id + i;
            puddle.x = e.x + Tmp.v1.x;
            puddle.y = e.y + Tmp.v1.y;
            puddle.amount = amount;
            puddle.tile = Vars.world.tileWorld(puddle.x, puddle.y);
            if(puddle.tile == null) puddle.tile = Vars.world.tileWorld(e.x, e.y);
            if(puddle.tile == null) continue;
            puddle.liquid = liquid;

            Draw.z(Layer.debris - 1f);
            liquid.drawPuddle(puddle);
        }

        e.scaled(80f, i -> {
            Draw.z(Layer.debris);
            Draw.color(fluidCol);
            Lines.stroke(i.fout() * 2f);
            Lines.circle(e.x, e.y, 4f + i.finpow() * radius * 1.5f);
        });

        int dropCount = 24;
        for(int j = 0; j < dropCount; j++){
            rand.setSeed(e.id + j + 1);
            float angle = rand.random(360f);
            float dist = rand.random(radius * 0.5f, radius * 2.5f);
            float lifeScl = rand.random(0.6f, 1f);
            float landTime = 80f * lifeScl;

            if(e.time < landTime){
                float peakH = rand.random(radius * 0.8f, radius * 1.8f);
                float curFin = e.time / landTime;
                float fout = 1f - curFin;
                Tmp.v1.trns(angle, dist * curFin);
                float z = Mathf.sin(curFin * Mathf.PI) * peakH;

                Draw.z(Layer.debris);
                Draw.color(sprayCol);
                Fill.circle(e.x + Tmp.v1.x, e.y + Tmp.v1.y + z, (1.2f * fout + 0.2f) * 1.5f);
            }else{
                float fadeProgress = (e.time - landTime) / (e.lifetime - landTime);
                float amount = (Puddles.maxLiquid / 4.5f) * rand.random(0.3f, 0.7f) * (1f - fadeProgress);
                if(amount <= 0.01f) continue;

                Tmp.v1.trns(angle, dist);
                Puddle puddle = Puddle.create();
                puddle.id = e.id + j + 100;
                puddle.x = e.x + Tmp.v1.x;
                puddle.y = e.y + Tmp.v1.y;
                puddle.amount = amount;
                puddle.tile = Vars.world.tileWorld(puddle.x, puddle.y);
                if(puddle.tile == null) puddle.tile = Vars.world.tileWorld(e.x, e.y);
                if(puddle.tile == null) continue;
                puddle.liquid = liquid;

                Draw.z(Layer.debris - 1f);
                liquid.drawPuddle(puddle);
            }
        }
    }).layer(Layer.debris).followParent(false),

    pumpFlow = new Effect(60f, e -> {
        if(!(e.data instanceof float[] data)) return;
        float f = e.fin() + data[0];
        if(f >= 1f) return;
        boolean in = data[1] > 0f;

        float reach = 14f;
        for(float d = 8f; d <= 16f; d += 8f){
            Tile tile = Vars.world.tileWorld(e.x + Angles.trnsx(e.rotation, d), e.y + Angles.trnsy(e.rotation, d));
            if(tile == null || tile.solid()){
                reach = d - 4f;
                break;
            }
        }
        if(reach <= 4f) return;

        rand.setSeed(e.id);
        float lane = rand.range(1f), t = in ? 1f - Interp.pow2In.apply(f) : Interp.pow2Out.apply(f), dist = 4f + t * 10f, side = lane * (1.5f + t * 2f);
        if(dist > reach){
            side += Mathf.sign(lane) * (dist - reach);
            dist = reach;
        }

        float px = e.x + Angles.trnsx(e.rotation, dist, side) + data[2], py = e.y + Angles.trnsy(e.rotation, dist, side) + data[3];
        for(Unit unit : Groups.unit.intersect(px - 16f, py - 16f, 32f, 32f)){
            float dx = px - unit.x, dy = py - unit.y, rad = unit.hitSize / 2f + 4f, q = Mathf.maxZero(1f - (dx * dx + dy * dy) / (rad * rad)) * 0.3f * Time.delta;
            data[2] += dx * q;
            data[3] += dy * q;
            px += dx * q;
            py += dy * q;
        }

        boolean air = e.color.equals(Color.white);
        Draw.color(air ? Color.lightGray : e.color, Mathf.slope(f) * (air ? 0.25f : 0.5f));
        for(int i = 0; i < 2; i++){
            Fill.circle(px + rand.range(1.5f), py + rand.range(1.5f), rand.random(0.3f, 0.8f) + Mathf.slope(f) * rand.random(0.6f, 1.2f));
        }
    }),

    sageFire = new Effect(180f, e -> {
        OlDraw.pillarEffect(e);
        float radius = e.rotation;
        float alpha = e.fout(Interp.pow2Out);

        rand.setSeed(e.id);
        for(int i = 0; i < 55; i++){
            float ang = rand.random(360f);
            float len = rand.random(radius * 0.85f);
            float vx = e.x + Angles.trnsx(ang, len);
            float vy = e.y + Angles.trnsy(ang, len);

            float pTime = (Time.time + rand.random(100f)) / 8f;
            float pSize = Mathf.absin(pTime, 1f, 1f);

            Draw.color(e.color, Color.white, rand.random(0.2f));
            Draw.alpha(alpha * pSize);
            OlDraw.effectCircle(vx, vy, (1.1f + rand.random(3f)) * pSize * alpha, i);
        }
        Draw.blend();
    }),

    sageWeaponShoot = new Effect(15f, e -> {
        Draw.color(Color.valueOf("d1efff"), Color.valueOf("8ca9e8"), e.fin());

        randLenVectors(e.id, 4, 12f * e.fin(), (x, y) -> {
            Fill.square(e.x + x, e.y + y, 2f * e.fout(), 45f);
        });

        Drawf.light(e.x, e.y, 20f * e.fout(), Color.valueOf("8ca9e8"), 0.5f);
    }),

    sageWeaponHit = new Effect(20f, e -> {
        Draw.color(Color.valueOf("d1efff"), Color.valueOf("8ca9e8"), e.fin());

        Lines.stroke(e.fout() * 1.6f);
        Lines.circle(e.x, e.y, 2f + 10f * e.finpow());

        rand.setSeed(e.id);

        for(int i = 0; i < 4; i++){
            float ang = rand.range(360f);
            float len = rand.random(3f, 18f) * e.finpow();
            vec.trns(ang, len);
            Drawf.tri(e.x + vec.x, e.y + vec.y, 1.5f * e.fout(), 5f * e.fout(), ang);
        }

        for(int i = 0; i < 3; i++){
            float ang = rand.random(360f);
            float len = rand.random(2f, 9f);
            Draw.color(Color.valueOf("d1efff"));
            Lines.stroke(e.fout() * 1.1f);
            Lines.lineAngle(e.x, e.y, ang, len * e.fout());
        }

        Drawf.light(e.x, e.y, 30f * e.fout(), Color.valueOf("8ca9e8"), 0.5f);
    }),

    sparkTrail = new Effect(25f, e -> {
        rand.setSeed(e.id);
        Color color1 = Color.valueOf("8ca9e8");
        Color color2 = Color.valueOf("d1efff");
        float fout = e.fout();
        float width = (1.2f + rand.random(0.8f)) * fout;
        float length = (2f + rand.random(4f)) * fout;

        if(rand.chance(0.25)){
            Draw.color(color1);
            Fill.circle(e.x, e.y, width);
            Draw.color(color2);
            Fill.circle(e.x, e.y, width * 0.6f);
        }else{
            Draw.color(color1);
            Fill.rect(e.x, e.y, length, width, e.rotation);
            Draw.color(color2);
            Fill.rect(e.x, e.y, length * 0.5f, width, e.rotation);
        }
    }).layer(Layer.bullet - 0.01f),

    helixBeam = new Effect(60f, e -> {
        if(!(e.data instanceof Bullet b)) return;
        ContinuousFlameBulletType type = (ContinuousFlameBulletType)b.type;
        float timeFade = e.fin() < 0.5f ? e.fin() / 0.5f : 1f - (e.fin() - 0.5f) / 0.5f;

        float mult = b.fin(type.lengthInterp);
        float realLength = Damage.findLength(b, type.length * mult, type.laserAbsorb, type.pierceCap);

        float z = Draw.z();
        Draw.z(Layer.bullet + 0.001f);

        float cos = Mathf.cosDeg(e.rotation);
        float sin = Mathf.sinDeg(e.rotation);
        float pCos = -sin, pSin = cos;

        rand.setSeed(b.id);
        float randOffset1 = rand.random(360f);
        float randOffset2 = rand.random(360f);
        float freq1 = 0.05f + rand.random(0.04f);
        float freq2 = 0.09f + rand.random(0.06f);

        float step = 1.5f;
        int segments = (int)(realLength / step);
        Color c2 = Color.valueOf("8CA9E8");

        for(int i = 0; i < segments; i++){
            float d1 = i * step, d2 = (i + 1) * step;
            float fade1 = 1f - (d1 / realLength), fade2 = 1f - (d2 / realLength);
            float startFade1 = Interp.smooth.apply(Math.min(d1 / 18f, 1f));
            float startFade2 = Interp.smooth.apply(Math.min(d2 / 18f, 1f));

            float amp1 = 6f * fade1 * startFade1 * Math.min(realLength / 40f, 1f);
            float amp2 = 6f * fade2 * startFade2 * Math.min(realLength / 40f, 1f);

            float wave1 = Mathf.sin(Time.time * 0.12f - d1 * freq1 + randOffset1) * 0.7f + Mathf.sin(Time.time * 0.22f + d1 * freq2 + randOffset2) * 0.3f;
            float wave2 = Mathf.sin(Time.time * 0.12f - d2 * freq1 + randOffset1) * 0.7f + Mathf.sin(Time.time * 0.22f + d2 * freq2 + randOffset2) * 0.3f;

            float w1 = 1.5f * fade1 * timeFade, w2 = 1.5f * fade2 * timeFade;
            float ox1 = pCos * w1 * 0.5f, oy1 = pSin * w1 * 0.5f;
            float ox2 = pCos * w2 * 0.5f, oy2 = pSin * w2 * 0.5f;

            float cx1 = e.x + cos * d1, cy1 = e.y + sin * d1;
            float cx2 = e.x + cos * d2, cy2 = e.y + sin * d2;

            float wv1 = wave1 * amp1, wv2 = wave2 * amp2;
            float tx1 = cx1 + pCos * wv1, ty1 = cy1 + pSin * wv1;
            float tx2 = cx2 + pCos * wv2, ty2 = cy2 + pSin * wv2;

            Draw.color(e.color);
            Fill.quad(tx1 - ox1, ty1 - oy1, tx1 + ox1, ty1 + oy1, tx2 + ox2, ty2 + oy2, tx2 - ox2, ty2 - oy2);

            wv1 = -wv1;
            wv2 = -wv2;
            tx1 = cx1 + pCos * wv1;
            ty1 = cy1 + pSin * wv1;
            tx2 = cx2 + pCos * wv2;
            ty2 = cy2 + pSin * wv2;

            Draw.color(c2);
            Fill.quad(tx1 - ox1, ty1 - oy1, tx1 + ox1, ty1 + oy1, tx2 + ox2, ty2 + oy2, tx2 - ox2, ty2 - oy2);
        }

        Draw.color();
        Draw.z(z);
    }),

    basilPulses = new Effect(60f, e -> {
        if(!(e.data instanceof Bullet b)) return;
        ContinuousFlameBulletType type = (ContinuousFlameBulletType)b.type;
        float timeFade = e.fin() < 0.5f ? e.fin() / 0.5f : 1f - (e.fin() - 0.5f) / 0.5f;

        float mult = b.fin(type.lengthInterp);
        float realLength = Damage.findLength(b, type.length * mult, type.laserAbsorb, type.pierceCap);

        float z = Draw.z();
        Draw.z(Layer.bullet + 0.001f);

        float cos = Mathf.cosDeg(e.rotation);
        float sin = Mathf.sinDeg(e.rotation);
        float pCos = -sin, pSin = cos;

        Color color1 = Color.valueOf("8ca9e8");
        Color color2 = Color.valueOf("d1efff");

        float baseSpeed = 0.025f;
        int particleCount = 4;
        for(int i = 0; i < particleCount; i++){
            rand.setSeed(b.id * 10L + i);
            float phase = rand.random(1.0f);
            float speedScale = 0.7f + rand.random(0.6f);

            float progress = ((Time.time * baseSpeed * speedScale) + phase) % 1f;

            float d = progress * realLength;

            float progressFade = progress < 0.2f ? (progress / 0.2f) : (1f - progress) / 0.8f;
            float fade = timeFade * progressFade;

            float offset = (2.5f + rand.random(4.5f)) * (rand.chance(0.5) ? 1f : -1f);
            float px = e.x + cos * d + pCos * offset;
            float py = e.y + sin * d + pSin * offset;

            float rectLen = (5f + rand.random(4f)) * fade;
            float rectWid = (1.5f + rand.random(1f)) * fade;

            Draw.color(color1);
            Draw.alpha(fade * 0.8f);
            Fill.rect(px, py, rectLen, rectWid, e.rotation);

            Draw.color(color2);
            Draw.alpha(fade);
            Fill.rect(px, py, rectLen * 0.5f, rectWid, e.rotation);
        }

        Draw.color();
        Draw.z(z);
    }),

    basilShoot = new Effect(24f, e -> {
        Draw.color(Color.valueOf("d1efff"), Color.valueOf("8ca9e8"), e.fin());
        Lines.stroke(e.fout() * 1.5f);
        Lines.circle(e.x, e.y, 1f + 14f * e.fin(Interp.pow2Out));

        rand.setSeed(e.id);
        for(int i = 0; i < 6; i++){
            float ang = e.rotation + rand.range(20f);
            float len = 8f + rand.random(12f);
            vec.trns(ang, 2f);
            Drawf.tri(e.x + vec.x, e.y + vec.y, 3f * e.fout(), len * e.fout(), ang);
        }

        Draw.color(Color.white, Color.valueOf("8ca9e8"), e.fin());
        randLenVectors(e.id, 4, 16f * e.fin(), e.rotation, 25f, (x, y) -> {
            Fill.square(e.x + x, e.y + y, 1.2f * e.fout(), 45f);
        });

        Drawf.light(e.x, e.y, 40f * e.fout(), Color.valueOf("8ca9e8"), 0.6f);
    }),

    basilSmoke = new Effect(40f, e -> {
        rand.setSeed(e.id);
        Draw.blend(Blending.additive);

        for(int i = 0; i < 3; i++){
            float ang = e.rotation + rand.range(4f);
            float speed = 40f + rand.random(35f);
            float vx = e.x + Angles.trnsx(ang, speed * e.fin(Interp.pow2Out));
            float vy = e.y + Angles.trnsy(ang, speed * e.fin(Interp.pow2Out));
            float size = (3f + rand.random(3f)) * e.fout(Interp.pow2Out);

            Draw.color(Color.valueOf("8ca9e8"));
            Draw.alpha(0.18f * e.fout());
            Fill.circle(vx, vy, size);
        }

        for(int i = 0; i < 4; i++){
            float ang = e.rotation + rand.range(3f);
            float speed = 50f + rand.random(30f);
            float dist = speed * e.fin(Interp.pow2Out);
            float sx = e.x + Angles.trnsx(ang, dist);
            float sy = e.y + Angles.trnsy(ang, dist);
            float len = (8f + rand.random(10f)) * e.fout();

            Lines.stroke(e.fout(), Color.valueOf("d1efff"));
            Lines.lineAngle(sx, sy, ang, len);
        }

        Lines.stroke(1.5f * e.fout());
        Draw.color(Color.valueOf("8ca9e8"), Color.valueOf("d1efff"), e.fin());
        Lines.circle(e.x, e.y, 2f + 6f * e.finpow());

        Draw.blend();
        Draw.color();
    }),

    sageCannonShoot = new Effect(15f, e -> {
        Draw.color(Color.white, Color.valueOf("8ca9e8"), e.fin());

        Lines.stroke(e.fout() * 1.5f);
        Lines.circle(e.x, e.y, 1f + 12f * e.fin(Interp.pow2Out));

        rand.setSeed(e.id);
        for(int i = 0; i < 6; i++){
            float ang = e.rotation + rand.range(30f);
            float len = 8f + rand.random(14f);
            vec.trns(ang, 3f);
            Drawf.tri(e.x + vec.x, e.y + vec.y, 3f * e.fout(), len * e.fout(), ang);
        }

        Drawf.light(e.x, e.y, 35f * e.fout(), Color.valueOf("8ca9e8"), 0.6f);
    }),

    scratchMarks = new Effect(110f, e -> {
        float ox = 0, oy = 0;
        if(e.data instanceof Bullet b && b.owner() instanceof Unit u){
            ox = u.vel.x * e.time;
            oy = u.vel.y * e.time;
        }

        for(int i : Mathf.signs){
            float tx = e.x + ox + Angles.trnsx(e.rotation - 90, 1.6f * i);
            float ty = e.y + Angles.trnsy(e.rotation - 90, 1.6f * i);

            Tmp.c1.set(Color.white).lerp(Pal.lightOrange, Mathf.clamp(e.fin() * 4f)).lerp(Color.black, e.fin());
            Draw.color(Tmp.c1);

            Lines.stroke(1.2f * e.fout(Interp.pow2Out));
            Lines.lineAngle(tx, ty, e.rotation, -4f);
        }

        Draw.color(Pal.lightOrange, Color.white, e.fin());
        final float fox = ox, foy = oy;
        if(rand.chance(0.5)){
            randLenVectors(e.id, 1, 12f * e.finpow(), e.rotation, 40f, (x, y) -> {
                Fill.circle(e.x + fox + x, e.y + foy + y, e.fout() * 1.1f);
            });
        }
    }).layer(Layer.blockOver),

    shootShockwave = new Effect(60f, e -> {
        Draw.color(Color.valueOf("8CA9E8"));
        float fin = Interp.circleOut.apply(e.fout());
        float fin2 = (new Interp.ExpOut(10f, 10f)).apply(e.fin());
        float fout = (new Interp.ExpOut(10f, 10f)).apply(e.fout());
        float progress = e.fin();
        float cover = 280f * fin2 - 40f * Mathf.slope(Interp.circleOut.apply(e.fin()));
        vec.trns(e.rotation, 5.5f - 15f * fin).add(e.x, e.y);
        OlDraw.donutEllipse(vec.x, vec.y, 4f * progress * fout, 7f * fout, 2f * progress * fout, 6f * fout, cover / 360f, -cover / 2f, e.rotation);
    }).followParent(true).rotWithParent(true),

    sageShockWave = new Effect(150f, 150f, e -> {
        OlDraw.pillarEffect(e);
        float rad = e.rotation * 0.25f;
        rand.setSeed(e.id);

        Draw.color(Color.white, e.color, e.fin() + 0.6f);
        float progress = Interp.circleOut.apply(Mathf.clamp(e.fin() * 3f));
        float circleRad = progress * rad * 4f;
        Lines.stroke(3.5f * e.fout(Interp.pow3Out));
        Lines.circle(e.x, e.y, circleRad);
        for(int i = 0; i < 10; i++){
            Tmp.v1.set(1, 0).setToRandomDirection(rand).scl(circleRad);
            float triWidth = rand.random(circleRad / 12, circleRad / 9) * e.fout(Interp.pow3Out) * 2f;
            float triLength = rand.random(circleRad / 6, circleRad / 3.5f) * (1 + e.fin()) / 2;
            Drawf.tri(e.x + Tmp.v1.x, e.y + Tmp.v1.y, triWidth, triLength, Tmp.v1.angle() - 180);
        }
        OlDraw.pillarGlow();

        Fill.light(e.x, e.y, Lines.circleVertices(circleRad), circleRad, Color.clear, Tmp.c1.set(Draw.getColor()).a(e.fout(Interp.pow5Out) * 0.25f));
        Draw.blend();
        Draw.z(Layer.effect);

        Drawf.light(e.x, e.y, rad * progress * 4f, e.color, 0.4f * e.fout());
    }).layer(Layer.effect + 0.001f),

    sageStar = new Effect(55f, 150f, e -> {
        OlDraw.pillarEffect(e);
        float radius = e.rotation;

        Draw.color(e.color);
        e.rotation = e.fin() * 200;
        for(int i = 0; i < 4; i++){
            Drawf.tri(e.x, e.y, e.fout(Interp.pow3Out) * (radius * 0.14f), e.fout(Interp.pow3Out) * (radius * 1.4f), e.rotation + (90 * i));
        }
        Draw.color(Color.white);
        for(int i = 0; i < 4; i++){
            Drawf.tri(e.x, e.y, e.fout(Interp.pow3Out) * (radius * 0.08f), e.fout(Interp.pow3Out) * (radius * 0.85f), e.rotation + (90 * i));
        }
        Draw.blend();
    }).layer(Layer.effect + 0.002f),

    staticStone = new Effect(250f, e -> {
        if(!(e.data instanceof RockData data)) return;

        Tile tile = Vars.world.tileWorld(e.x, e.y);
        boolean liquid = tile != null && tile.floor().isLiquid;
        boolean deep = tile != null && !tile.floor().shallow;

        if(liquid){
            Draw.z(Layer.debris);
            Draw.color(e.color);
            Draw.mixcol(tile.floor().mapColor, 0.2f + 0.6f * e.fin());
            Draw.alpha(e.fout());

            float sinkTime = e.finpow();

            if(deep){
                float sinkY = -12f * sinkTime;

                float sway = Mathf.randomSeedRange(e.id, 5f) * sinkTime;
                float rot = Mathf.randomSeed(e.id) * 360 + Mathf.randomSeedRange(e.id + 1, 20f) * sinkTime;

                Draw.rect(data.region, e.x + sway, e.y + sinkY, rot);
            }else{
                Draw.rect(data.region, e.x, e.y + Math.max(-Interp.pow2In.apply(sinkTime) * 8f, -3f), Mathf.randomSeed(e.id) * 360);
            }

            Draw.mixcol();
            return;
        }

        Draw.z(Layer.power + 0.1f);
        Draw.color(e.color);
        Draw.alpha(e.fout());
        Draw.rect(data.region, e.x, e.y, Mathf.randomSeed(e.id) * 360);
    }),

    praetorianCookoffTrail = new Effect(60f, 150f, e -> {
        if(!(e.data instanceof float[] d)) return;
        if(e.time > d[2]) return;
        float fin = e.time / d[2];

        float angle = Mathf.angle(d[0] - e.x, d[1] - e.y);

        float x = Mathf.lerp(e.x, d[0], fin);
        float y = Mathf.lerp(e.y, d[1], fin);

        float waveFrequency = 1.5f + ((e.id + 1) % 3) * 0.5f;
        float waveAmplitude = 10f + (e.id % 6);
        float waveSide = (e.id % 2 == 0 ? 1f : -1f);
        float offset = Mathf.sin(fin * Mathf.PI * waveFrequency) * waveAmplitude * waveSide * Mathf.sin(fin * Mathf.PI);

        x += Angles.trnsx(angle + 90f, offset);
        y += Angles.trnsy(angle + 90f, offset);

        float scale = Mathf.sin(fin * Mathf.PI);

        Draw.blend(Blending.additive);
        Draw.color(Color.valueOf("feb380"));

        float spin1 = fin * 120f;
        float spin2 = -fin * 80f + 45f;
        for(int i = 0; i < 4; i++){
            Drawf.tri(x, y, 5f * scale, 20f * scale, spin1 + (i * 90f));
        }
        for(int i = 0; i < 4; i++){
            Drawf.tri(x, y, 2.5f * scale, 9f * scale, spin2 + (i * 90f));
        }
        Draw.blend();
    }),

    praetorianMissileLaunch = new Effect(40f, e -> {
        float ox = e.x + Angles.trnsx(e.rotation + 180f, 6f);
        float oy = e.y + Angles.trnsy(e.rotation + 180f, 6f);

        Angles.randLenVectors(e.id, 4, 10f * e.fin(Interp.pow3Out), e.rotation + 180f, 20f, (x, y) -> {
            float size = 1.5f + 1.5f * e.fout();
            Draw.color(Pal.lightOrange, Pal.lighterOrange, e.fin());
            Fill.circle(ox + x, oy + y, size * e.fout());
        });

        Angles.randLenVectors(e.id + 1, 6, 16f * e.fin(Interp.pow3Out), e.rotation + 180f, 25f, (x, y) -> {
            float size = 2f + 2f * e.fout();
            Draw.color(Color.gray, Color.darkGray, e.fin());
            Fill.circle(ox + x, oy + y, size * e.fout());
        });
    }),

    praetorianMissileExplosion = new Effect(80f, 150f, e -> {
        e.scaled(30f, s -> {
            Draw.color(Color.white, Pal.lightOrange, s.fin());
            Lines.stroke(3.5f * s.fout());
            Lines.circle(e.x, e.y, 4f + 30f * s.fin(Interp.pow3Out));

            Drawf.light(e.x, e.y, 90f * s.fout(), Pal.lightOrange, 0.7f * s.fout());
        });

        e.scaled(25f, s -> {
            Draw.color(Pal.lighterOrange);
            Draw.blend(Blending.additive);

            float spin = s.fin() * 45f;
            for(int i = 0; i < 4; i++){
                Drawf.tri(e.x, e.y, 8f * s.fout(), 35f * s.fout(Interp.pow2Out), spin + (i * 90f));
            }
            for(int i = 0; i < 4; i++){
                Drawf.tri(e.x, e.y, 4f * s.fout(), 15f * s.fout(Interp.pow2Out), spin + 45f + (i * 90f));
            }
            Draw.blend();
        });

        e.scaled(50f, s -> {
            Draw.color(Pal.lightOrange, Color.gray, s.fin());
            Lines.stroke(1.5f * s.fout());
            Angles.randLenVectors(e.id, 12, 10f + 50f * s.fin(Interp.pow5Out), (x, y) -> {
                Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 3f + s.fout() * 6f);
            });
        });

        Draw.color(Color.darkGray, Color.gray, e.fin());
        Draw.alpha(Mathf.clamp(e.fout() * 2f));
        Angles.randLenVectors(e.id + 1, 8, 40f * e.fin(Interp.pow3Out), (x, y) -> {
            Fill.circle(e.x + x, e.y + y, e.fout() * 5f + 1f);
        });
    }),

    praetorianDeathExplosion = new Effect(140f, 400f, e -> {
        e.scaled(50f, s -> {
            Draw.color(Color.white, Pal.lightOrange, s.fin());
            Lines.stroke(5f * s.fout());
            Lines.circle(e.x, e.y, 10f + 65f * s.fin(Interp.pow3Out));

            Drawf.light(e.x, e.y, 160f * s.fout(), Pal.lightOrange, 0.8f * s.fout());
        });

        e.scaled(40f, s -> {
            Draw.color(Pal.lighterOrange);
            Draw.blend(Blending.additive);

            float spin1 = s.fin() * 90f;
            for(int i = 0; i < 4; i++){
                Drawf.tri(e.x, e.y, 12f * s.fout(), 70f * s.fout(Interp.pow2Out), spin1 + (i * 90f));
            }
            float spin2 = -s.fin() * 60f + 45f;
            for(int i = 0; i < 4; i++){
                Drawf.tri(e.x, e.y, 8f * s.fout(), 45f * s.fout(Interp.pow2Out), spin2 + (i * 90f));
            }
            Draw.blend();
        });

        e.scaled(70f, s -> {
            Draw.color(Pal.lightOrange, Color.gray, s.fin());
            Lines.stroke(2.5f * s.fout());
            Angles.randLenVectors(e.id, 25, 20f + 90f * s.fin(Interp.pow5Out), (x, y) -> {
                Lines.lineAngle(e.x + x, e.y + y, Mathf.angle(x, y), 4f + s.fout() * 8f);
            });
        });

        Draw.color(Color.darkGray, Color.gray, e.fin());
        Draw.alpha(Mathf.clamp(e.fout() * 2f));
        Angles.randLenVectors(e.id + 1, 15, 70f * e.fin(Interp.pow3Out), (x, y) -> {
            Fill.circle(e.x + x, e.y + y, e.fout() * 8f + 2f);
        });
    }),

    capsuleShockwave = new Effect(40f, 400f, e -> {
        Draw.color(e.color, 0.75f);
        Lines.stroke(e.fout() * 3f);
        Lines.circle(e.x, e.y, 4f + e.finpow() * e.rotation * Vars.tilesize * 6.5f);
    }),

    capsuleThrustDust = new Effect(90f, 500f, e -> {
        float hsize = e.rotation * Vars.tilesize / 2f;

        rand.setSeed(e.id);
        for(int i = 0; i < 10; i++){
            float ang = rand.random(360f), start = rand.random(hsize);
            float len = hsize * rand.random(1.5f, 6f), rad = hsize * rand.random(0.35f, 0.6f);

            e.scaled(e.lifetime * rand.random(0.5f, 1f), s -> {
                vec.trns(ang, start + len * s.finpow());
                Draw.color(e.color, s.fout(0.1f));
                Fill.circle(e.x + vec.x, e.y + vec.y, rad * s.fout(0.2f));
            });
        }
    }).layer(Layer.groundUnit + 1f),

    capsuleLandDust = new Effect(220f, 400f, e -> {
        float hsize = e.rotation * Vars.tilesize / 2f;

        rand.setSeed(e.id);
        for(int i = 0; i < 28 * e.rotation; i++){
            float px = e.x + rand.range(hsize), py = e.y + rand.range(hsize);
            float ang = Mathf.angle(px - e.x, py - e.y) + rand.range(20f);
            float len = hsize * rand.random(2f, 11f), rad = hsize * rand.random(0.6f, 1.1f);

            e.scaled(e.lifetime * rand.random(0.4f, 1f), s -> {
                vec.trns(ang, len * s.finpow());
                Draw.color(e.color, s.fout(0.1f));
                Fill.circle(px + vec.x, py + vec.y, rad * s.fout(0.2f));
            });
        }
    }).layer(Layer.groundUnit + 1f),

    capsuleLandSparks = new Effect(85f, 200f, e -> {
        float hsize = e.rotation * Vars.tilesize / 2f;

        rand.setSeed(e.id);
        for(int i = 0; i < 26; i++){
            float ang = rand.random(360f), len = rand.random(20f, 70f);
            float edge = hsize / Math.max(Math.abs(Mathf.cosDeg(ang)), Math.abs(Mathf.sinDeg(ang)));

            e.scaled(e.lifetime * rand.random(0.45f, 1f), s -> {
                vec.trns(ang, edge + len * s.fin(Interp.pow2Out));
                Draw.color(Color.white, Pal.lightOrange, s.fin());
                Lines.stroke(0.5f + s.fout() * 1.2f);
                Lines.lineAngle(e.x + vec.x, e.y + vec.y, ang, s.fout() * 5f + 1.5f);
            });
        }
    }),

    capsuleImpact = new MultiEffect(
    new SoundEffect(Sounds.wreckFallBig, capsuleShockwave){{
        minPitch = maxPitch = 0.65f;
        minVolume = maxVolume = 1.8f;
    }},
    new SoundEffect(Sounds.explosionArtilleryShockBig, capsuleLandDust){{
        minPitch = maxPitch = 0.75f;
        minVolume = maxVolume = 1.3f;
    }},
    capsuleLandSparks
    ),

    capsuleVapor = new Effect(1f, e -> {
        if(!(e.data instanceof LandingCapsuleBuild b) || e.fin() <= 0.01f) return;

        float strength = e.fin(), h = b.height(b.fallFin()), hs = b.hitSize() / 2f, length = hs * 10f * strength;
        int layers = 12;
        for(int i = 0; i < layers; i++){
            float f = i / (layers - 1f), z = h + hs * 0.5f + length * f, depth = b.camZ - z;
            if(depth < 8f) break;

            float alpha = (1f - f) * 0.8f * strength * Mathf.clamp((depth - 8f) / 20f);
            Vec2 p = b.path(z, Tmp.v1);
            float r = hs * (1.1f + 0.7f * f) * b.project(p.x, p.y, z, p) * Mathf.sqrt2;

            Draw.color(Tmp.c1.set(Color.white).lerp(Pal.lightFlame, Mathf.curve(f, 0f, 0.3f)).lerp(Pal.darkFlame, Mathf.curve(f, 0.3f, 1f)), alpha * 0.2f);
            Fill.poly(p.x, p.y, 4, r, e.rotation + 45f);

            if(i == 0){
                Draw.color(Pal.lightFlame, alpha);
                Lines.stroke(alpha * 1.5f);
                Lines.poly(p.x, p.y, 4, r, e.rotation + 45f);
            }
        }
        Draw.reset();
    }),

    bounceWall = new Effect(16f, e -> {
        color(Pal.stoneGray);
        Lines.stroke(0.5f + e.fout());

        randLenVectors(e.id, 4, e.finpow() * 9f, e.rotation, 120f, (x, y) -> {
            Fill.circle(e.x + x, e.y + y, e.fout() * 1.5f + 0.2f);
        });

        e.scaled(6f, s -> {
            color(Color.white, Pal.stoneGray, s.fin());
            Lines.stroke(0.4f + s.fout());
            Lines.circle(s.x, s.y, s.fin() * 5f);
        });
    }),

    ramHit = new Effect(20f, e -> {
        color(Pal.stoneGray);
        Lines.stroke(0.7f + e.fout());

        randLenVectors(e.id, 7, e.finpow() * 16f, (x, y) -> {
            Fill.circle(e.x + x, e.y + y, e.fout() * 2f + 0.3f);
        });

        e.scaled(8f, s -> {
            color(Color.white, Pal.stoneGray, s.fin());
            Lines.stroke(0.5f + s.fout());
            Lines.circle(s.x, s.y, s.fin() * 7f);
        });
    }),

    bladeDestroy = new Effect(90f, 100f, e -> {
        if(!(e.data instanceof BladeDestroyData data)) return;
        rand.setSeed(e.id);

        e.lifetime = rand.random(70f, 130f);

        Tmp.v1.trns(rand.random(360f), rand.random(data.region.width / 4f) * e.finpow());
        float ox = Tmp.v1.x, oy = Tmp.v1.y;

        float rot = e.rotation + rand.range(15f) + rand.range(45f) * e.fin();

        Draw.alpha(e.foutpowdown());
        if(data.outline != null && data.outline.found()){
            Draw.rect(
            data.outline, e.x + ox, e.y + oy,
            data.outline.width * Draw.scl * data.scale * data.side,
            data.outline.height * Draw.scl * data.scale,
            rot
            );
        }

        Draw.rect(
        data.region, e.x + ox, e.y + oy,
        data.region.width * Draw.scl * data.scale * data.side,
        data.region.height * Draw.scl * data.scale,
        rot
        );
    }).layer(Layer.flyingUnitLow - 1f),

    //nukes
    //TODO: this is horrid. maybe i should make this all read better?
    nukeFireball = new Effect(120f, 2000f, e -> {
        float size = e.rotation;
        Draw.blend(Blending.additive);
        float pulse = Interp.pow3Out.apply(Mathf.curve(e.time, 0f, 3f)) * (1f - Interp.smooth.apply(Mathf.curve(e.time, 6f, 22f)));
        Draw.color(blastWhite, pulse * 0.75f);
        Fill.circle(e.x, e.y, size * 0.7f * pulse);
        Draw.blend();
        Drawf.light(e.x, e.y, size * 5f, blastOrange, e.fout() * 0.9f);
    }),

    nukeSparks = new Effect(135f, 1200f, e -> {
        if(BlastRenderer.obscured()) return;
        float size = e.rotation;

        Draw.blend(Blending.additive);
        int count = Math.min(22 + (int)(size * 0.5f), 64);
        for(int i = 0; i < count; i++){
            rand.setSeed(e.id * 131L + i);
            float delay = rand.random(1f, 18f), life = rand.random(60f, 108f);
            float f = Mathf.curve(e.time, delay, delay + life);
            if(f <= 0f || f >= 1f) continue;

            float angle = rand.random(360f), start = size * rand.random(0.08f, 0.45f);
            float reach = size * rand.random(1.5f, 5.4f), tail = rand.random(3f, 7f) / life;
            float width = size * rand.random(0.024f, 0.046f);
            float fade = Interp.smooth.apply(Mathf.curve(f, 0f, 0.07f)) * (1f - Interp.smooth.apply(Mathf.curve(f, 0.6f, 1f)));
            Tmp.c1.set(Pal.lighterOrange).lerp(Pal.lightOrange, Mathf.curve(f, 0.05f, 0.45f)).lerp(Color.gray, Mathf.curve(f, 0.45f, 1f));

            float dist = start + (reach - start) * Interp.pow2Out.apply(f);
            float tailDist = start + (reach - start) * Interp.pow2Out.apply(Math.max(f - tail, 0f));
            float px = e.x + Angles.trnsx(angle, dist), py = e.y + Angles.trnsy(angle, dist);

            Draw.color(Tmp.c1, fade * 0.85f);
            Lines.stroke(width);
            Lines.lineAngle(px, py, angle + 180f, dist - tailDist);
        }
        Draw.blend();
    }).layer(Layer.flyingUnit + 2.055f),

    nukeWallDust = new Effect(160f, 300f, e -> {
        rand.setSeed(e.id);
        for(int i = 0; i < 5; i++){
            float ang = e.rotation + rand.range(30f), start = rand.random(Vars.tilesize / 2f);
            float len = Vars.tilesize * rand.random(2f, 8f), rad = rand.random(2.5f, 5.5f);
            float px = e.x + rand.range(Vars.tilesize / 2f), py = e.y + rand.range(Vars.tilesize / 2f);

            e.scaled(e.lifetime * rand.random(0.5f, 1f), s -> {
                vec.trns(ang, start + len * s.finpow());
                Draw.color(Tmp.c1.set(e.color).lerp(Color.black, 0.55f + 0.3f * s.fin()), s.fout(0.1f) * 0.85f);
                Fill.circle(px + vec.x, py + vec.y, rad * s.fout(0.2f));
            });
        }
    }).layer(Layer.blockOver + 1f),

    nukeMushroom = new Effect(780f, 6000f, e -> {
        if(BlastRenderer.obscured()) return;
        float size = e.rotation, t = e.time, rise = Interp.pow2Out.apply(Mathf.curve(t, 15f, 240f));
        float spread = Interp.pow2Out.apply(Mathf.curve(t, 60f, 600f)), dissolve = Interp.smooth.apply(Mathf.curve(e.fin(), 0.55f, 1f)), fade = 1f - dissolve;
        float feed = mushroomFeed(t), formation = Interp.smooth.apply(Mathf.curve(t, 35f, 160f));
        float capRadius = size * (1.35f - formation * 0.35f + spread * 0.45f + dissolve * 0.3f) * (0.15f + 0.85f * Interp.pow3Out.apply(Mathf.curve(t, 5f, 50f)));
        float capLayer = Layer.flyingUnit + 2.07f + Mathf.randomSeed(e.id) * 0.01f;
        Color cloudHot = Tmp.c3.set(blastWhite).lerp(blastOrange, 0.45f * Interp.smooth.apply(Mathf.curve(t, 18f, 100f)));

        int stemCount = 36, capCount = 42, ringCount = 48, capturedCount = 36;
        int ringStart = stemCount + capCount, total = ringStart + ringCount;
        rand.setSeed(e.id);
        for(int i = 0; i < total; i++){
            boolean isRing = i >= ringStart, isCap = i >= stemCount && !isRing;
            long seed = e.id * 71L + i * 13L;
            float x, y, height, radius, light, hot, density, top, layer;
            if(isRing){
                boolean captured = i < ringStart + capturedCount;
                float delay = Mathf.randomSeed(seed + 7, 0f, 12f);
                float age = Math.max(t - delay, 0f), travel = age / Mathf.randomSeed(seed + 2, 60f, 90f);
                float decay = (float)Math.exp(-travel), birth = 1f - (float)Math.exp(-age / 25f);
                float pull = captured ? 1f - (float)Math.exp(-travel * 0.6f) : 0f;
                float reach = captured ? Mathf.randomSeed(seed + 1, 1.25f, 2.4f) : Mathf.randomSeed(seed + 1, 2.6f, 4f);
                float direction = (i - ringStart) * 137.5f + Mathf.randomSeedRange(seed, 18f) + Mathf.randomSeedRange(seed + 10, 20f) * (1f - (float)Math.exp(-age / 110f));
                float target = Mathf.randomSeed(seed + 11, 0.78f, 0.94f), impulse = target + (reach - target) * (float)Math.E;

                float out = size * (captured ? target + (-target + impulse * travel) * decay : reach * (1f - (float)Math.exp(-age / 60f)));
                height = birth * (0.3f + 2.3f * pull + Mathf.randomSeed(seed + 3, 0f, 0.3f));
                radius = size * Mathf.randomSeed(seed + 4, 0.4f, 0.55f) * birth * Mathf.lerp(1f, 1.2f, pull);
                hot = 0.92f * (1f - Interp.smooth.apply(Mathf.curve(t, 70f, 270f + Mathf.randomSeedRange(seed + 5, 30f))));
                top = 0f;
                light = Mathf.clamp(0.55f + 0.2f * Mathf.cosDeg(direction - 135f));
                density = (0.34f + 0.1f * hot) * (1f - Interp.smooth.apply(Mathf.curve(t, 340f, 560f)));
                if(!captured){
                    float cooling = Interp.smooth.apply(Mathf.curve(t, 60f, 240f - reach * 18f + Mathf.randomSeedRange(seed + 12, 15f)));
                    hot *= 1f - cooling;
                    density *= 1f - cooling;
                    radius *= 1f - cooling * 0.6f;
                }
                layer = Layer.flyingUnit + 2.025f + (i - ringStart) * 0.0001f;
                x = Angles.trnsx(direction, out);
                y = Angles.trnsy(direction, out);
            }else if(isCap){
                float edge = Mathf.sqrt((i - stemCount + 0.5f) / capCount), roll = Mathf.randomSeed(seed, 360f) + t * 0.18f;
                float direction = i * 137.5f + Mathf.randomSeedRange(seed + 1, 12f);
                float out = capRadius * (edge * 0.82f + Mathf.sinDeg(roll) * 0.045f * formation) * (0.35f + 0.65f * formation);
                float cooling = Mathf.randomSeedRange(seed + 3, 30f);
                hot = 1f - Interp.smooth.apply(Mathf.curve(t, 60f + (1f - edge) * 100f, 430f + (1f - edge) * 180f + cooling));
                height = rise * (8.5f + 1.6f * Mathf.sqrt(1f - edge * edge) + 0.25f * Mathf.cosDeg(roll) * formation);
                radius = capRadius * Mathf.randomSeed(seed + 2, 0.45f, 0.57f);
                top = Mathf.clamp(1f - edge * 0.7f + Mathf.randomSeedRange(seed + 4, 0.15f));
                light = Mathf.clamp(0.5f + 0.25f * top + 0.18f * edge * Mathf.cosDeg(direction - 135f));
                density = 0.26f + 0.1f * hot;
                layer = capLayer;
                x = Angles.trnsx(direction, out);
                y = Angles.trnsy(direction, out);
            }else{
                float f = (i / (float)stemCount + t / (mushroomPeriod * 2f)) % 1f, angle = Mathf.randomSeed(seed, 360f) + t * 0.04f, out = size * (0.12f + 0.2f * dissolve);
                height = 9f * rise * f;
                radius = size * (0.36f + 0.5f * Mathf.pow(1f - f, 3f));
                light = Mathf.clamp(0.35f + 0.4f * f + 0.15f * Mathf.cosDeg(angle - 135f));
                hot = (1f - Interp.smooth.apply(Mathf.curve(t, 45f, 230f))) * (0.5f + f * 0.25f);
                density = Mathf.clamp(f * 10f) * Mathf.clamp((1f - f) * 4f);
                top = 0f;
                layer = Layer.flyingUnit + 2f + f * 0.05f;
                x = Angles.trnsx(angle, out);
                y = Angles.trnsy(angle, out);
            }
            radius *= Interp.pow3Out.apply(Mathf.curve(t, isCap || isRing ? 8f : 30f, isCap || isRing ? 80f : 120f)) * (1f + dissolve * 0.6f) * (1f + Physics.hMul(height));
            Vec2 p = Physics.parallax(vec.set(x, y).add(e.x, e.y), height);
            float opacity = fade * (isCap || isRing ? density : 0.35f * density);
            float under = isCap ? 1f - Mathf.pow(1f - opacity, 1f - top) : opacity, over = isCap ? 1f - Mathf.pow(1f - opacity, top) : 0f;
            Tmp.c1.set(Color.darkGray).lerp(Color.lightGray, light)
                .lerp(blastEmber, Mathf.curve(hot, 0f, 0.3f)).lerp(blastOrange, Mathf.curve(hot, 0.15f, 0.75f)).lerp(cloudHot, Mathf.curve(hot, 0.65f, 1f)).mul(0.8f + 0.2f * fade);
            float emission = hot * hot * fade * (isCap ? top : density) * 0.45f;
            float emissionColor = Tmp.c2.set(blastOrange).lerp(cloudHot, Mathf.curve(hot, 0.55f, 1f)).toFloatBits();
            for(int j = 0; j < 5; j++){
                float a = rand.random(360f), dst = radius * 0.6f * Mathf.sqrt(rand.nextFloat()), r = radius * rand.random(0.32f, 0.6f);
                float px = p.x + Angles.trnsx(a, dst), py = p.y + Angles.trnsy(a, dst);
                OlDraw.afterglow(px, py, r, emissionColor, emission);
                if(under > 0.002f){
                    Draw.z(layer);
                    Draw.color(Tmp.c1, under);
                    Fill.circle(px, py, r);
                }
                if(over > 0.002f){
                    Draw.z(capLayer + 0.005f);
                    Draw.color(Tmp.c1, over);
                    Fill.circle(px, py, r);
                }
            }
        }

        Vec2 glow = Physics.parallax(vec.set(e.x, e.y), 9f * rise);
        Drawf.light(glow.x, glow.y, size * 5f, blastOrange, feed * 0.85f);
    }).layer(Layer.flyingUnit + 2f),

    nukeAfterglow = new Effect(300f, 1500f, e -> {
        if(BlastRenderer.obscured()) return;
        float size = e.rotation * 1.8f;
        rand.setSeed(e.id);
        for(int i = 0; i < 48; i++){
            float delay = rand.random(0.12f), life = rand.random(0.8f, 1f);
            float f = Mathf.curve(e.fin(), delay, delay + (1f - delay) * life);
            float angle = rand.random(360f), roll = rand.random(360f) + e.time * rand.random(0.15f, 0.3f);
            float dst = size * rand.random(0.2f, 1.05f) * Interp.pow5Out.apply(f) * (1f - 0.25f * Interp.pow2In.apply(f));
            float birth = Interp.pow3Out.apply(Mathf.curve(f, 0f, 0.12f));
            float radius = size * rand.random(0.22f, 0.36f) * birth * Interp.pow5Out.apply(1f - f);
            float alpha = (1f - Interp.smooth.apply(Mathf.curve(f, 0.65f, 1f))) * (1f - Interp.smooth.apply(Mathf.curve(dst / size, 0.55f, 1.05f)));
            float x = e.x + Angles.trnsx(angle, dst) + Mathf.cosDeg(roll) * size * 0.12f, y = e.y + Angles.trnsy(angle, dst) + Mathf.sinDeg(roll) * size * 0.12f;
            Draw.color(blastWhite, blastOrange, blastEmber, Interp.pow2In.apply(f));
            float color = Draw.getColorPacked();
            float energy = alpha * birth;
            OlDraw.afterglow(x, y, radius, color, alpha * energy * 0.6f);

            Draw.z(Layer.flyingUnit + 2.015f);
            Draw.color(Tmp.c1.set(Draw.getColor()).mul(Mathf.sqrt(energy)), alpha * 0.28f);
            Fill.circle(x, y, radius);
        }
        Drawf.light(e.x, e.y, size * 3f, blastOrange, e.fout() * 0.6f);
    }).layer(Layer.flyingUnit + 2.015f),

    nukeDust = new Effect(780f, 6000f, e -> {
        if(BlastRenderer.obscured()) return;
        rand.setSeed(e.id);
        int count = 60;
        for(int i = 0; i < count; i++){
            float edge = Mathf.sqrt((i + rand.nextFloat()) / count), angle = i * 137.5f + rand.range(20f);
            float roll = rand.random(360f), spin = rand.random(0.3f, 0.65f) * (rand.chance(0.5f) ? 1f : -1f);
            float size = e.rotation, dst = size * 3.5f * edge, radius = size * rand.random(0.44f, 0.66f), lift = rand.random(0.6f, 1f);
            float age = e.time - (e.data instanceof Wave w ? w.arrival(dst) : Wave.arrival(dst, size * NuclearBlasts.shockRange / NuclearBlasts.mushroomSize, NuclearBlasts.shockTime));
            if(age <= 0f) continue;
            float birth = Interp.pow2Out.apply(Mathf.curve(age, 0f, 45f));
            float push = Interp.pow3Out.apply(Mathf.curve(age, 0f, 90f)), grow = Interp.pow2Out.apply(Mathf.curve(age, 0f, 350f));
            float pull = Interp.smooth.apply(Mathf.curve(age, 90f, 520f)), settle = Interp.smooth.apply(Mathf.curve(e.time, 380f + edge * 280f, 500f + edge * 280f));
            float churn = roll + e.time * spin;
            float out = dst + size * 0.6f * push - dst * 0.2f * pull + size * 0.16f * grow * Mathf.cosDeg(churn);
            float height = Math.max(0.2f * push + (1f - edge) * pull + 0.12f * grow * Mathf.sinDeg(churn), 0f) * lift * (1f - settle);
            Vec2 p = Physics.parallax(vec.trns(angle, out).add(e.x, e.y), height);

            Draw.z(Layer.flyingUnit + 1.98f + i * 0.0001f);
            Draw.color(Tmp.c1.set(Color.lightGray).lerp(Color.gray, 0.5f * grow).lerp(Pal.rubble, 0.2f), 0.45f * Mathf.lerp(0.5f, 1f, edge) * (1f - Interp.smooth.apply(Mathf.curve(settle, 0.6f, 1f))));
            radius *= birth * (0.6f + grow * 1.2f) * (1f - settle) * (1f + Physics.hMul(height));
            for(int j = 0; j < 3; j++){
                float a = angle + j * 120f + churn, d = radius * 0.4f;
                Fill.circle(p.x + Angles.trnsx(a, d), p.y + Angles.trnsy(a, d), radius * 0.6f);
            }
        }
    }).layer(Layer.flyingUnit + 2f - 0.01f),

    nukeImprint = new Effect(3600f, 1000f, e -> {
        if(!(e.data instanceof Imprint im) || BlastRenderer.obscured()) return;
        Draw.alpha(1f - Mathf.curve(e.fin(), 0.98f));
        Draw.rect(im.region, im.x, im.y, im.width, im.height, im.rotation);
    }).layer(Layer.scorch + 1f),

    nukeVapor = new Effect(160f, 1200f, e -> {
        float size = e.data instanceof Vapor v ? v.size() : 10f;
        boolean radial = e.data instanceof Vapor v && v.radial();
        float grain = Math.min(size, 4f);
        rand.setSeed(e.id);

        int count = Math.min(20 + (int)(size * size * 0.5f), 48);
        float c = 0.25f;
        for(int i = 0; i < count; i++){
            float l = rand.nextFloat() * c;
            float f = Mathf.curve(e.fin(), l, ((1f - c) + l) * rand.random(0.8f, 1f));
            float len = rand.random(0.5f, 1f) * (80f + grain * 10f) * Interp.pow2In.apply(f);
            float off = Mathf.sqrt(rand.nextFloat()) * size, ang = rand.random(360f), rng = rand.range(10f);
            float scl = (grain / 2f) * rand.random(0.9f, 1.1f) * (f < 0.1f ? f / 0.1f : 1f - (f - 0.1f) / 0.9f);

            if(f > 0f && f < 1f){
                Vec2 v = Tmp.v1.trns(ang, off).add(e.x, e.y).add(Tmp.v2.trns((radial ? ang : e.rotation) + rng, len));
                float glow = 1f - Interp.smooth.apply(Mathf.curve(f, 0.05f, 0.45f));
                if(glow > 0f){
                    Draw.z(Layer.effect + 0.005f);
                    Draw.blend(Blending.additive);
                    Draw.color(blastWhite, blastOrange, 1f - glow);
                    Fill.circle(v.x, v.y, scl * 0.65f * Mathf.sqrt(glow));
                    Draw.blend();
                }
                Draw.z(Layer.flyingUnit);
                Draw.color(blastOrange, blastEmber, Pal.rubble, Interp.pow3Out.apply(f));
                Fill.circle(v.x, v.y, scl);
            }
        }
    }).layer(Layer.flyingUnit);

    private static float mushroomFeed(float time){
        return 1f - Interp.smooth.apply(Mathf.curve(time, 120f, 650f));
    }
}