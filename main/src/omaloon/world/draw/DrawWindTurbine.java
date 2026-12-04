package omaloon.world.draw;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.graphics.gl.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import arc.util.pooling.*;
import mindustry.entities.units.*;
import mindustry.game.EventType.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.world.*;
import mindustry.world.draw.*;

public class DrawWindTurbine extends DrawBlock{
    public static final FrameBuffer shadowBuffer = Core.graphics == null ? null : new FrameBuffer(Pixmap.Format.rgba8888, Core.graphics.getWidth(), Core.graphics.getHeight(), false, true);
    public static final Seq<TurbineDrawCall> shadowBufferDrawCalls = new Seq<>();

    static{
        if(Core.graphics != null){
            Events.on(ResizeEvent.class, e -> shadowBuffer.resize(Core.graphics.getWidth(), Core.graphics.getHeight()));
            Events.run(Trigger.draw, () -> Draw.draw(Layer.power + 0.2f, DrawWindTurbine::renderShadows));
            Events.on(DisposeEvent.class, e -> shadowBuffer.dispose());
        }
    }

    public String suffix = "-rotator";
    public float rotateSpeed = 1f,
    beamStroke = 1.6f, armLength = 10f,
    minShadowOffset = -3.5f, shadowOffset = -16f, topOffset = -12f;
    public float[] bladeShape = {2.875f, -3.25f, 2.875f, 3.25f, 1.625f, 3.25f, 0.875f, 2.5f, 0.875f, -2.5f, 1.625f, -3.25f};
    public int blades = 3;
    public TextureRegion rotatorRegion, rotatorRegionRev, topRegion, capRegion;

    public DrawWindTurbine(String suffix){
        this.suffix = suffix;
    }

    public DrawWindTurbine(){
    }

    private static void renderShadows(){
        var calls = shadowBufferDrawCalls;
        if(calls.isEmpty()) return;

        shadowBuffer.begin(Color.clear);

        Gl.clear(Gl.stencilBufferBit);

        Gl.enable(Gl.stencilTest);
        Gl.stencilMask(0xFF);
        Gl.colorMask(false, false, false, false);
        Gl.stencilFunc(Gl.always, 1, 0xFF);
        Gl.stencilOp(Gl.replace, Gl.replace, Gl.replace);

        for(var c : calls) c.d.drawArms(c.x, c.y, c.r);
        Draw.flush();

        Gl.colorMask(true, true, true, true);
        Gl.stencilFunc(Gl.notequal, 1, 0xFF);
        Gl.stencilOp(Gl.keep, Gl.keep, Gl.keep);

        for(var c : calls){
            Lines.stroke(c.d.beamStroke);
            Lines.line(c.x, c.y, c.x + c.d.topOffset, c.y + c.d.topOffset, false);
        }
        Draw.flush();

        Gl.disable(Gl.stencilTest);

        for(var c : calls) Draw.rect(c.d.capRegion, c.x + c.d.topOffset, c.y + c.d.topOffset);
        for(var c : calls){
            float bx = c.x + c.d.topOffset + 1f, by = c.y + c.d.topOffset + 0.5f, far = c.d.shadowOffset + 1.5f, near = c.d.minShadowOffset - 1.5f;
            for(int k = 0; k < c.d.blades; k++){
                float a = c.r + k * 360f / c.d.blades, tx = Angles.trnsx(a, c.d.armLength + 0.7f), ty = Angles.trnsy(a, c.d.armLength + 0.7f);
                Lines.line(bx, by, c.x + far + tx, c.y + far + ty);
                Lines.line(bx, by, c.x + near + tx, c.y + near + ty);
            }
        }
        Draw.flush();

        Gl.colorMask(false, false, false, true);
        Draw.blend(new Blending(Gl.zero, Gl.oneMinusSrcAlpha));
        Draw.color(Color.white);
        for(var c : calls) Draw.rect(c.d.capRegion, c.x, c.y);
        Draw.flush();
        Draw.blend();
        Gl.colorMask(true, true, true, true);

        Gl.enable(Gl.stencilTest);
        Gl.stencilFunc(Gl.equal, 1, 0xFF);
        Gl.stencilOp(Gl.keep, Gl.keep, Gl.keep);

        for(var c : calls) c.d.drawBlades(c.x, c.y, c.r, false);
        for(var c : calls) c.d.drawSweep(c.x, c.y, c.r, 0f, c.d.minShadowOffset);
        Draw.flush();

        Gl.disable(Gl.stencilTest);

        for(var c : calls){
            c.d.drawBlades(c.x + c.d.minShadowOffset, c.y + c.d.minShadowOffset, c.r, false);
            c.d.drawBlades(c.x + c.d.shadowOffset, c.y + c.d.shadowOffset, c.r, false);
        }
        for(var c : calls) c.d.drawSweep(c.x, c.y, c.r, c.d.minShadowOffset, c.d.shadowOffset);

        shadowBuffer.end();
        Draw.color(Pal.shadow, Pal.shadow.a);
        Draw.rect(Draw.wrap(shadowBuffer.getTexture()), Core.camera.position.x, Core.camera.position.y, Core.camera.width, -Core.camera.height);
        Draw.reset();

        Pools.freeAll(calls);
        calls.clear();
    }

    public void drawArms(float x, float y, float rotation){
        for(int k = 0; k < blades; k++){
            float a = rotation + k * 360f / blades;
            Draw.rect(topRegion, x + Angles.trnsx(a, armLength / 2f), y + Angles.trnsy(a, armLength / 2f), a);
        }
    }

    public void drawBlades(float x, float y, float rotation, boolean rev){
        float alpha = Draw.getColorAlpha();

        for(int k = 0; k < blades; k++){
            float a = rotation + k * 360f / blades, bx = x + Angles.trnsx(a, armLength), by = y + Angles.trnsy(a, armLength);
            Draw.rect(rotatorRegion, bx, by, a);

            if(rev){
                Draw.alpha((0.5f - 0.5f * Mathf.sinDeg(a)) * alpha);
                Draw.rect(rotatorRegionRev, bx, by, a);
                Draw.alpha(alpha);
            }
        }
    }

    public void drawSweep(float x, float y, float rotation, float from, float to){
        for(int k = 0; k < blades; k++){
            float a = rotation + k * 360f / blades, cos = Mathf.cosDeg(a), sin = Mathf.sinDeg(a);
            float minX = 0f, minY = 0f, maxX = 0f, maxY = 0f;

            for(int i = 0; i < bladeShape.length; i += 2){
                float vx = bladeShape[i] * cos - bladeShape[i + 1] * sin, vy = bladeShape[i] * sin + bladeShape[i + 1] * cos;
                if(i == 0 || vx - vy < minX - minY){
                    minX = vx;
                    minY = vy;
                }
                if(i == 0 || vx - vy > maxX - maxY){
                    maxX = vx;
                    maxY = vy;
                }
            }

            float bx = x + cos * armLength, by = y + sin * armLength;
            Fill.quad(bx + maxX + from, by + maxY + from, bx + minX + from, by + minY + from, bx + minX + to, by + minY + to, bx + maxX + to, by + maxY + to);
        }
    }

    @Override
    public void draw(Building build){
        float r = build.totalProgress() * rotateSpeed;

        Draw.z(Layer.power + 0.1f);
        drawArms(build.x, build.y, r);
        Draw.rect(capRegion, build.x, build.y);

        Draw.z(Layer.power + 0.3f);
        drawBlades(build.x, build.y, r, true);
        Draw.reset();

        shadowBufferDrawCalls.add(Pools.obtain(TurbineDrawCall.class, TurbineDrawCall::new).set(this, build.x, build.y, r));
    }

    @Override
    public void drawPlan(Block block, BuildPlan plan, Eachable<BuildPlan> list){
        drawArms(plan.drawx(), plan.drawy(), 0f);
        drawBlades(plan.drawx(), plan.drawy(), 0f, true);
        Draw.rect(capRegion, plan.drawx(), plan.drawy());
    }

    @Override
    public TextureRegion[] icons(Block block){
        return new TextureRegion[]{capRegion};
    }

    @Override
    public void load(Block block){
        rotatorRegion = Core.atlas.find(block.name + suffix);
        rotatorRegionRev = Core.atlas.find(block.name + suffix + "-rev");
        topRegion = Core.atlas.find(block.name + suffix + "-top");
        capRegion = Core.atlas.find(block.name + suffix + "-cap");
    }

    public static class TurbineDrawCall{
        DrawWindTurbine d;
        float x, y, r;

        TurbineDrawCall set(DrawWindTurbine d, float x, float y, float r){
            this.d = d;
            this.x = x;
            this.y = y;
            this.r = r;
            return this;
        }
    }
}