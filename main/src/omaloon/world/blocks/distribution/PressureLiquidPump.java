package omaloon.world.blocks.distribution;

import arc.*;
import arc.graphics.*;
import arc.graphics.g2d.*;
import arc.math.*;
import arc.struct.*;
import arc.util.*;
import arc.util.io.*;
import mindustry.*;
import mindustry.entities.*;
import mindustry.entities.units.*;
import mindustry.type.*;
import mindustry.world.draw.*;
import mindustry.world.meta.*;
import omaloon.annotations.Annotations.*;
import omaloon.content.*;
import omaloon.content.blocks.*;
import omaloon.graphics.*;
import omaloon.math.*;
import omaloon.world.*;
import omaloon.world.interfaces.*;
import omaloon.world.meta.*;
import omaloon.world.meta.PressureTank.*;

import static mindustry.Vars.renderer;
import static mindustry.type.Liquid.animationFrames;

public class PressureLiquidPump extends GenericPressureBlock implements ConnectedTile{
    public float pumpStrength = 0.1f;

    public float pressureDifference = 10;

    public float liquidPadding = 3f;
    public float smoothAlphaSpeed = 0.014f;

    public float effectInterval = 12f;
    public Effect flowEffect = OlFx.pumpFlow;
    public PressureLiquidConduit tube = (PressureLiquidConduit)OlDistributionBlocks.liquidTube;
    public @Nullable DrawBlock drawer;

    public TextureRegion[][] liquidRegions;
    public @Load(value = "@-bottom", fallBack = "omaloon-liquid-bottom") TextureRegion bottomRegion;
    public @Load("@-arrow") TextureRegion arrowRegion;

    public PressureLiquidPump(String name){
        super(name);
        rotate = true;
        destructible = true;
        update = true;
        saveConfig = copyConfig = true;
    }

    @Override
    public boolean connectsTo(BuildPlan ref, BuildPlan other){
        return (facingEdge(ref, other, ref.rotation % 2) || facingEdge(ref, other, 2 + ref.rotation % 2)) &&
        !(other.block instanceof PressureLiquidPump && other.rotation != ref.rotation);
    }

    @Override
    public void drawPlanRegion(BuildPlan plan, Eachable<BuildPlan> list){
        Draw.rect(bottomRegion, plan.drawx(), plan.drawy());
        Draw.rect(region, plan.drawx(), plan.drawy(), plan.rotation % 2 * -90f);
        Draw.rect(arrowRegion, plan.drawx(), plan.drawy(), plan.rotation * 90f);

        if(drawer != null) drawer.drawPlan(this, plan, list);
    }

    @Override
    public TextureRegion[] icons(){
        return drawer == null ? new TextureRegion[]{region} : Seq.with(region).addAll(drawer.icons(this)).toArray(TextureRegion.class);
    }

    @Override
    public void loadIcon(){
        super.loadIcon();
        uiIcon = Core.atlas.find(name + "-ui", uiIcon);
    }

    @Override
    public void init(){
        pressureConfig.hasPressure = true;
        pressureConfig.acceptsPressure = pressureConfig.outputsPressure = false;

        super.init();

        pressureConfig.group = TankGroup.pumps;
    }

    @Override
    public void load(){
        super.load();
        if(drawer != null) drawer.load(this);

        liquidRegions = new TextureRegion[2][animationFrames];
        if(renderer != null){
            var frames = renderer.getFluidFrames();

            for(int fluid = 0; fluid < 2; fluid++){
                for(int frame = 0; frame < animationFrames; frame++){
                    TextureRegion result = new TextureRegion(frames[fluid][frame]);
                    result.setHeight(result.height - liquidPadding);
                    result.setWidth(result.width - liquidPadding);
                    result.setX(result.getX() + liquidPadding);
                    result.setY(result.getY() + liquidPadding);
                    liquidRegions[fluid][frame] = result;
                }
            }
        }
    }

    @Override
    public int mask(BuildPlan plan, Eachable<BuildPlan> list){
        int[] tiling = {0};

        list.each(next -> {
            try{
                if(
                next.breaking ||
                next == plan ||
                !(next.block instanceof PressureBlock && ((PressureBlock)next.block).pressureConfig().hasPressure)
                ) return;

                if(!(next.block instanceof ConnectedTile a && !a.connectsTo(next, plan)) || connectsTo(plan, next)){
                    if(facingEdge(plan, next, Mathf.mod((1 + plan.rotation) % 2 - 1, 4))){
                        tiling[0] |= 1;
                    }else if(facingEdge(plan, next, Mathf.mod((1 + plan.rotation) % 2 - 1 + 2, 4))) tiling[0] |= 2;
                }
            }catch(Exception ignored){
            }
        });

        return tiling[0];
    }

    @Override
    public void setBars(){
        super.setBars();
        removeBar("omaloon-fluid-bar");
    }

    @Override
    public void setStats(){
        super.setStats();
        stats.remove(Stat.liquidCapacity);
        stats.add(OlStats.pumpStrength, pumpStrength * 60f, StatUnit.liquidSecond);
        stats.add(OlStats.pressureGradient, StatValues.number(pressureDifference, OlStats.pressureUnit, false));
    }

    public class PressureLiquidPumpBuild extends GenericPressureBlockBuild{
        public int tiling;
        public float smoothAlpha, totalProgress, effectTimer;

        public boolean functioning;

        @Override
        public boolean acceptsFluid(HasPressure from, @Nullable Liquid liquid, float amount){
            return false;
        }

        @Override
        public float ambientVolume(){
            return 1f / chainSize();
        }

        /**
         * Returns the length of the pump chain
         */
        public int chainSize(){
            return pressure.section.builds.size;
        }

        @Override
        public boolean connects(HasPressure to){
            return
            super.connects(to) &&
            (
            front() == to || back() == to ||
            !proximity.contains(to.toBuilding())
            ) &&
            (
            !(to instanceof PressureLiquidPumpBuild pump) ||
            pump.rotation == rotation
            );
        }

        public void drawLiquid(){
            HasPressure front = getTo();
            HasPressure back = getFrom();

            @Nullable Liquid frontLiquid = front != null && front.pressure() != null ? front.pressure().getMain() : null;
            @Nullable Liquid backLiquid = back != null && back.pressure() != null ? back.pressure().getMain() : null;
            @Nullable Liquid pumpLiquid = backLiquid != null ? backLiquid : frontLiquid;

            Color drawColor = Tmp.c1.set(
            frontLiquid == null ? Color.clear : frontLiquid.color
            ).lerp(
            backLiquid == null ? Color.clear : backLiquid.color, 0.5f
            );

            float alpha = 0;
            alpha += frontLiquid != null ? 0.5f : 0f;
            alpha += backLiquid != null ? 0.5f : 0f;

            smoothAlpha = Mathf.approachDelta(smoothAlpha, alpha, smoothAlphaSpeed);

            if(pumpLiquid != null){
                Draw.color(drawColor, smoothAlpha);
                Draw.rect(liquidRegions[Mathf.num(pumpLiquid.gas)][pumpLiquid.getAnimationFrame()], x, y);
                Draw.color();
            }
        }

        @Override
        public float totalProgress(){
            return totalProgress;
        }

        @Override
        public void draw(){
            Draw.rect(bottomRegion, x, y);
            if(tiling != 0) drawLiquid();

            int mask = 0;
            if((tiling & 1) != 0) mask |= 1 << rotation;
            if((tiling & 2) != 0) mask |= 1 << (rotation + 2) % 4;

            for(int dir = 0; dir < 4; dir++){
                if((mask & (1 << dir)) != 0) OlDraw.drawEdge(tube.topRegions[dir % 2 == 0 ? 5 : 10], 0f, dir, 0.4375f, x, y);
            }

            Draw.rect(block.region, x, y, rotation % 2 * -90f);
            Draw.rect(arrowRegion, x, y, rotdeg());

            if(drawer != null) drawer.draw(this);
        }

        /**
         * Returns the building at the start of the pump chain.
         */
        public @Nullable HasPressure getFrom(){
            PressureLiquidPumpBuild last = this;
            HasPressure out = back() instanceof HasPressure back ? back.getFluidDestination(last, null) : null;
            while(out instanceof PressureLiquidPumpBuild pump){
                if(!HasPressure.connects(pump, last)) return null;
                last = pump;
                out = pump.back() instanceof HasPressure back ? back.getFluidDestination(last, null) : null;
            }
            return (out != null && HasPressure.connects(out, last)) ? out : null;
        }

        /**
         * Returns the building at the end of the pump chain.
         */
        public @Nullable HasPressure getTo(){
            PressureLiquidPumpBuild last = this;
            HasPressure out = front() instanceof HasPressure front ? front.getFluidDestination(last, null) : null;
            while(out instanceof PressureLiquidPumpBuild pump){
                if(!HasPressure.connects(pump, last)) return null;
                last = pump;
                out = pump.front() instanceof HasPressure front ? front.getFluidDestination(last, null) : null;
            }
            return (out != null && HasPressure.connects(out, last)) ? out : null;
        }

        @Override
        public void onPressureGraphUpdate(){
            tiling = 0;
            if(front() instanceof HasPressure front && HasPressure.connects(this, front.getFluidDestination(this, null))) tiling |= 1;
            if(back() instanceof HasPressure back && HasPressure.connects(this, back.getFluidDestination(this, null))) tiling |= 2;
        }

        @Override
        public boolean outputsFluid(HasPressure to, @Nullable Liquid liquid, float amount){
            return false;
        }

        @Override
        public void read(Reads read, byte revision){
            super.read(read, revision);
            smoothAlpha = read.f();
            effectTimer = -1f;
        }

        @Override
        public boolean shouldAmbientSound(){
            return functioning;
        }

        @Override
        public void updateTile(){
            totalProgress += edelta();

            if(efficiency > 0){
                HasPressure front = getTo();
                HasPressure back = getFrom();
                boolean frontOpen = front == null && !(front() instanceof PressureLiquidPumpBuild p && p.rotation == rotation);
                boolean backOpen = back == null && !(back() instanceof PressureLiquidPumpBuild p && p.rotation == rotation);

                functioning = false;
                float effectDir = 0f;
                @Nullable Liquid effectLiquid = null;
                for(int i = -1; i < Vars.content.liquids().size; i++){
                    Liquid pumpLiquid = Vars.content.liquid(i);

                    float frontPressure = front == null ? 0 : front.getPressure(pumpLiquid);
                    float backPressure = back == null ? 0 : back.getPressure(pumpLiquid);

                    float maxFlow = Mathf.clamp(
                        Physics.fluidFlow(
                            backPressure + pressureDifference * chainSize(),
                            back == null ? 8 : back.pressureConfig().fluidCapacity,
                            frontPressure,
                            front == null ? 8 : front.pressureConfig().fluidCapacity,
                            OlLiquids.getDensity(pumpLiquid),
                            1, 1
                        ),
                        pumpLiquid == null ? Float.NEGATIVE_INFINITY : (front != null ? -front.getFluid(pumpLiquid) : 0),
                        pumpLiquid == null ? Float.POSITIVE_INFINITY : (back != null ? back.getFluid(pumpLiquid) : 0)
                    );

                    if(back != null){
                        pressure.pressures[0] = back.totalPressure();
                    }else pressure.pressures[0] = 0;
                    if(front != null){
                        pressure.pressures[0] += front.totalPressure();
                    }
                    pressure.pressures[0] /= 2f;

                    float flow = Mathf.clamp(
                        (maxFlow > 0 ? pumpStrength : -pumpStrength) * efficiency / chainSize() * Time.delta,
                        -Math.abs(maxFlow),
                        Math.abs(maxFlow)
                    );

                    if(!Mathf.zero(flow, 0.001f) && (pumpLiquid == null || (flow > 0 ? back != null && back.getFluid(pumpLiquid) > 0.001f : front != null && front.getFluid(pumpLiquid) > 0.001f))){
                        effectDir = Mathf.sign(flow);
                        if(pumpLiquid != null) effectLiquid = pumpLiquid;
                    }

                    functioning |= !Mathf.zero(flow, 0.001f) || (front != null && back != null);

                    if(
                        front == null || back == null ||
                            (front.acceptsFluid(back, pumpLiquid, flow) &&
                                back.outputsFluid(front, pumpLiquid, flow))
                    ){
                        if(front != null){
                            front.addFluid(pumpLiquid, flow);
                        }else if(pumpLiquid != null && flow > 0) Puddles.deposit(tile.nearby(rotation), tile, pumpLiquid, flow);
                        if(back != null){
                            back.removeFluid(pumpLiquid, flow);
                        }else if(pumpLiquid != null && flow < 0) Puddles.deposit(tile.nearby((rotation + 2) % 4), tile, pumpLiquid, -flow);
                    }
                }

                if(effectDir == 0f){
                    effectTimer = 0f;
                    return;
                }

                if(!wasVisible){
                    effectTimer = -1f;
                    return;
                }

                boolean prefill = effectTimer < 0f;
                if(prefill || (effectTimer -= Time.delta) <= 0f){
                    effectTimer = prefill ? effectInterval : effectTimer + effectInterval;
                    Color color = effectLiquid == null ? Color.white : effectLiquid.color;
                    boolean out = effectDir > 0;
                    for(float age = 0f; age < 1f; age += prefill ? effectInterval / flowEffect.lifetime : 1f){
                        if(frontOpen) flowEffect.at(x, y, rotdeg(), out ? color : Color.white, new float[]{age, out ? 0f : 1f, 0f, 0f});
                        if(backOpen) flowEffect.at(x, y, rotdeg() + 180f, out ? Color.white : color, new float[]{age, out ? 1f : 0f, 0f, 0f});
                    }
                }
            }
        }

        @Override
        public void write(Writes write){
            super.write(write);
            write.f(smoothAlpha);
        }
    }
}