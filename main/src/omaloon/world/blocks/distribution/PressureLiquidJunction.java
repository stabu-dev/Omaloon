package omaloon.world.blocks.distribution;

import arc.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.entities.units.*;
import mindustry.game.*;
import mindustry.gen.*;
import mindustry.graphics.*;
import mindustry.type.*;
import mindustry.world.*;
import omaloon.annotations.Annotations.*;
import omaloon.content.blocks.*;
import omaloon.graphics.*;
import omaloon.world.*;
import omaloon.world.graph.*;
import omaloon.world.interfaces.*;
import omaloon.world.meta.*;
import omaloon.world.meta.PressureTank.*;
import omaloon.world.modules.*;

import static mindustry.Vars.*;
import static mindustry.type.Liquid.*;

public class PressureLiquidJunction extends GenericPressureBlock{
    public PressureLiquidConduit tube = (PressureLiquidConduit)OlDistributionBlocks.liquidTube;

    public @Load("@-side1") TextureRegion side1;
    public @Load("@-side2") TextureRegion side2;
    public @Load(value = "@-bottom", fallBack = "omaloon-liquid-bottom") TextureRegion bottomRegion;
    public TextureRegion[][][] liquidRegions;

    public PressureLiquidJunction(String name){
        super(name);
        update = true;
        destructible = true;
    }

    @Override
    public void init(){
        pressureConfig.hasPressure = pressureConfig.acceptsPressure = pressureConfig.outputsPressure = true;
        super.init();
        if(pressureConfig.group == null) pressureConfig.group = TankGroup.transportation;
    }

    @Override
    public void setBars(){
        super.setBars();
        removeBar("omaloon-fluid-bar");
        removeBar("omaloon-pressure-bar");
    }

    @Override
    public void load(){
        super.load();

        liquidRegions = new TextureRegion[2][2][animationFrames];
        if(renderer != null){
            var frames = renderer.getFluidFrames();
            float pad = tube.liquidPadding + 2f; // +1px з кожного боку = на 2px вужче за трубу

            for(int axis = 0; axis < 2; axis++){
                float left = axis == 1 ? pad : 0f, right = axis == 1 ? pad : 0f;
                float top = axis == 0 ? pad : 0f, bottom = axis == 0 ? pad : 0f;

                for(int fluid = 0; fluid < 2; fluid++){
                    for(int frame = 0; frame < animationFrames; frame++){
                        TextureRegion base = frames[fluid][frame];
                        TextureRegion result = new TextureRegion(base);

                        result.setX(base.getX() + left);
                        result.setY(base.getY() + top);
                        result.setWidth(base.width - left - right);
                        result.setHeight(base.height - top - bottom);

                        liquidRegions[axis][fluid][frame] = result;
                    }
                }
            }
        }
    }

    @Override
    public void loadIcon(){
        super.loadIcon();
        uiIcon = Core.atlas.find(name + "-ui", uiIcon);
    }

    @Override
    protected TextureRegion[] icons(){
        return new TextureRegion[]{bottomRegion, region};
    }

    private void drawFrame(float x, float y, int openSides){
        Draw.rect(region, x, y);
        for(int side = 0; side < 4; side++){
            if((openSides & (1 << side)) != 0) continue;

            if(side == 2){
                Draw.rect(side2, x, y, -side2.width * side2.scl(), side2.height * side2.scl());
            }else{
                Draw.rect(side == 3 ? side2 : side1, x, y, side * 90f);
            }
        }
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        Draw.rect(bottomRegion, plan.drawx(), plan.drawy());
        drawFrame(plan.drawx(), plan.drawy(), 0);
    }

    @Override
    public boolean canReplace(Block other){
        return super.canReplace(other) || other instanceof PressureLiquidConduit;
    }

    public class PressureLiquidJunctionBuild extends Building implements HasPressure{
        public JunctionLane[] lanes = {new JunctionLane(0), new JunctionLane(1)};
        public int openSides;

        @Override
        public Building create(Block block, Team team){
            super.create(block, team);
            for(JunctionLane lane : lanes) lane.pressureGraph().addRaw(lane);
            return this;
        }

        @Override
        public void onProximityUpdate(){
            super.onProximityUpdate();
            for(JunctionLane lane : lanes) new PressureGraph().floodMergeGraph(lane);
        }

        @Override
        public void draw(){
            Draw.rect(bottomRegion, x, y);
            for(JunctionLane lane : lanes){
                Liquid main = lane.pressure.getMain();
                lane.smoothAlpha = Mathf.approachDelta(lane.smoothAlpha, main == null ? 0f : lane.getFluid(main) / (lane.getFluid(main) + Math.abs(lane.getFluid(null))), tube.smoothAlphaSpeed);
                if(main == null || lane.smoothAlpha <= 0.001f) continue;

                Drawf.liquid(liquidRegions[lane.axis][main.gas ? 1 : 0][main.getAnimationFrame()], x, y, Mathf.clamp(lane.smoothAlpha), main.color.write(Tmp.c1).a(1f));
            }

            for(int side = 0; side < 4; side++){
                if((openSides & (1 << side)) != 0) OlDraw.drawEdge(tube.topRegions[side % 2 == 0 ? 5 : 10], 0f, side, 0.4375f, x, y);
            }

            drawFrame(x, y, openSides);
        }

        @Override
        public HasPressure getFluidDestination(HasPressure from, @Nullable Liquid fluid){
            return lanes[Math.max(from.toBuilding().relativeTo(tile.x, tile.y), 0) % 2];
        }

        @Override
        public boolean connects(HasPressure to){
            return false;
        }

        @Override
        public Seq<HasPressure> connections(){
            return Seq.with();
        }

        @Override
        public @Nullable PressureModule pressure(){
            return null;
        }

        @Override
        public PressureConfig pressureConfig(){
            return pressureConfig;
        }

        @Override
        public byte version(){
            return 1;
        }

        @Override
        public void write(Writes write){
            super.write(write);
            for(JunctionLane lane : lanes) lane.pressure.write(write);
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            if(revision >= 1){
                for(JunctionLane lane : lanes) lane.pressure.read(read);
            }else{
                new PressureModule().read(read);
            }
        }

        public class JunctionLane implements HasPressure{
            public final int axis;
            public PressureModule pressure = new PressureModule();
            public float smoothAlpha;

            public JunctionLane(int axis){
                this.axis = axis;
            }

            @Override
            public boolean connects(HasPressure to){
                Building other = to.toBuilding();
                return HasPressure.super.connects(to) && (other == nearby(axis) || other == nearby(axis + 2));
            }

            @Override
            public Seq<HasPressure> connections(){
                Seq<HasPressure> out = new Seq<>(2);
                for(int side = axis; side < 4; side += 2){
                    if(nearby(side) instanceof HasPressure other){
                        HasPressure next = other.getFluidDestination(this, null);
                        if(next != null && HasPressure.connects(this, next)) out.add(next);
                    }
                }
                return out;
            }

            @Override
            public void onPressureGraphUpdate(){
                for(int side = axis; side < 4; side += 2){
                    boolean open = nearby(side) instanceof HasPressure other && HasPressure.connects(this, other.getFluidDestination(this, null));
                    openSides = open ? openSides | (1 << side) : openSides & ~(1 << side);
                }
            }

            @Override
            public PressureModule pressure(){
                return pressure;
            }

            @Override
            public PressureConfig pressureConfig(){
                return pressureConfig;
            }

            @Override
            public Building toBuilding(){
                return PressureLiquidJunctionBuild.this;
            }
        }
    }
}
