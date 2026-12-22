package com.sp.init;

import com.sp.SPBRevamped;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.util.Identifier;

public class ModModelLayers {
    public static final EntityModelLayer SMILER = new EntityModelLayer(new Identifier(SPBRevamped.MOD_ID, "smiler"), "main");
    public static final EntityModelLayer PARTYGOER = new EntityModelLayer(new Identifier(SPBRevamped.MOD_ID, "partygoer"), "main");
    public static final EntityModelLayer NEIGHBOR = new EntityModelLayer(new Identifier(SPBRevamped.MOD_ID, "neighbor"), "main");
    public static final EntityModelLayer PAPER_POLICE = new EntityModelLayer(new Identifier(SPBRevamped.MOD_ID, "paper_police"), "main");

}
