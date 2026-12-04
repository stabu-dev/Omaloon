package omaloon.content.blocks;

import mindustry.type.*;
import mindustry.world.*;
import omaloon.annotations.Annotations.*;
import omaloon.content.*;
import omaloon.gen.*;
import omaloon.world.blocks.distribution.*;
import omaloon.world.draw.*;
import omaloon.world.meta.*;

import static mindustry.type.ItemStack.*;

public class OlDistributionBlocks{
    public static Block
    // items
    tubeConveyor, tubeDistributor, tubeJunction, tubeBridge, tubeSorter, tubeOverflowGate, tubeUnderflowGate,

    // liquids
    liquidTube, liquidJunction, liquidBridge;

    public static @Merge(base = PressureLiquidPump.class, value = {Areac.class}) Block vanePump;

    public static void load(){
        //region items
        tubeConveyor = new TubeConveyor("tube-conveyor"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 1
            ));
            researchCost = empty;
            health = 65;
            speed = 0.03f;
            displayedSpeed = 4.2f;
        }};

        tubeDistributor = new TubeRouter("tube-distributor"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 3
            ));
            researchCost = empty;
            speed = 60f / 4.2f;
            buildCostMultiplier = 4f;
            health = 65;
        }};

        tubeJunction = new TubeJunction("tube-junction"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 3
            ));
            researchCostMultiplier = 0.3f;
            health = 65;

            ((TubeConveyor)tubeConveyor).junctionReplacement = this;
        }};

        tubeBridge = new TubeItemBridge("tube-bridge-conveyor"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 3,
            OlItems.nickel, 2
            ));
            researchCostMultiplier = 0.3f;
            fadeIn = moveArrows = false;
            range = 4;
            speed = 60f / 4.2f;
            arrowSpacing = 6f;
            bufferCapacity = 14;

            ((TubeConveyor)tubeConveyor).bridgeReplacement = this;
        }};

        tubeSorter = new TubeSorter("tube-sorter"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 3,
            OlItems.nickel, 2, OlItems.composite, 1
            ));
            researchCostMultiplier = 0.3f;
            health = 65;
        }};

        tubeOverflowGate = new TubeGate("tube-overflow-gate"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 3,
            OlItems.nickel, 2, OlItems.composite, 1
            ));
            researchCostMultiplier = 0.3f;
            speed = 60f / 4.2f;
            health = 65;
        }};

        tubeUnderflowGate = new TubeGate("tube-underflow-gate"){{
            requirements(Category.distribution, with(
            OlItems.cobalt, 3,
            OlItems.nickel, 2, OlItems.composite, 1
            ));
            reverse = true;
            researchCostMultiplier = 0.3f;
            speed = 60f / 4.2f;
            health = 65;
        }};
        //endregion

        //region liquids
        liquidTube = new PressureLiquidConduit("liquid-tube"){{
            requirements(Category.liquid, with(
            OlItems.cobalt, 2
            ));
            researchCost = with(
            OlItems.cobalt, 10
            );

            pressureConfig = new PressureConfig(){{
                // TODO generify this for transportation blocks or disable it on non transportation blocks?
                fluidReacts = true;
            }};
        }};

        liquidJunction = new PressureLiquidJunction("liquid-junction"){{
            requirements(Category.liquid, with(
            OlItems.cobalt, 5
            ));
            researchCostMultiplier = 0.3f;
        }};

        liquidBridge = new PressureLiquidBridge("liquid-bridge"){{
            requirements(Category.liquid, with(
            OlItems.cobalt, 2,
            OlItems.nickel, 3
            ));
            range = 32f;

            pressureConfig = new PressureConfig(){{
                fluidReacts = true;
            }};
        }};

        vanePump = new AreaPressureLiquidPump("vane-pump"){{
            requirements(Category.liquid, with(
            OlItems.cobalt, 4
            ));
            researchCost = with(
            OlItems.cobalt, 25
            );
            range = 8;
            drawer = new DrawWindTurbine(){{
                rotateSpeed = 1.4f;
                armLength = 7f;
                minShadowOffset = -2.6f;
                shadowOffset = -12f;
                topOffset = -9f;
            }};
        }};
        //endregion
    }
}
