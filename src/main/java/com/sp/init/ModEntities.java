package com.sp.init;

import com.sp.SPBRevamped;
import com.sp.entity.custom.FunCoinEntity;
import com.sp.entity.custom.NeighborEntity;
import com.sp.entity.custom.PartygoerEntity;
import com.sp.entity.custom.SlideSeatEntity;
import com.sp.entity.custom.PaperPoliceEntity;
import com.sp.entity.custom.SkinWalkerEntity;
import com.sp.entity.custom.SmilerEntity;
import com.sp.entity.custom.WalkerEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class ModEntities {

    public static final EntityType<SkinWalkerEntity> SKIN_WALKER_ENTITY = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "skin_walker"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, SkinWalkerEntity::new).dimensions(EntityDimensions.fixed(0.6f, 2.0f)).build());

    public static final EntityType<SmilerEntity> SMILER_ENTITY = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "smiler"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, SmilerEntity::new).dimensions(EntityDimensions.fixed(0.6f, 2.0f)).build());

    public static final EntityType<WalkerEntity> WALKER_ENTITY = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "walker"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, WalkerEntity::new).dimensions(EntityDimensions.fixed(2.0f, 2.0f)).build());

    public static final EntityType<PaperPoliceEntity> PAPER_POLICE_ENTITY = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "paper_police"),
            FabricEntityTypeBuilder.create(SpawnGroup.MONSTER, PaperPoliceEntity::new).dimensions(EntityDimensions.fixed(0.7f, 1.8f)).build());

    public static final EntityType<PartygoerEntity> PARTYGOER = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "partygoer"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, PartygoerEntity::new).dimensions(EntityDimensions.fixed(0.6f, 1.9f)).trackRangeBlocks(96).build());

    public static final EntityType<SlideSeatEntity> SLIDE_SEAT = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "slide_seat"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, SlideSeatEntity::new).dimensions(EntityDimensions.fixed(0.5f, 0.5f))
                    .trackRangeBlocks(64).trackedUpdateRate(1).forceTrackedVelocityUpdates(true).build());

    public static final EntityType<FunCoinEntity> FUN_COIN = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "fun_coin"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, FunCoinEntity::new).dimensions(EntityDimensions.fixed(0.5f, 0.5f)).trackRangeBlocks(64).build());

    public static final EntityType<NeighborEntity> NEIGHBOR_ENTITY = Registry.register(Registries.ENTITY_TYPE,
            new Identifier(SPBRevamped.MOD_ID, "neighbor"),
            FabricEntityTypeBuilder.create(SpawnGroup.MISC, NeighborEntity::new).dimensions(EntityDimensions.fixed(0.6f, 2.6f)).trackRangeBlocks(96).build());
}
