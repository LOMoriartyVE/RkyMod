package net.rky.rkymod.mixin;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.rky.rkymod.network.SyncPlayerDataPayload;
import net.rky.rkymod.util.PlayerDataAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntity.class)
public class PlayerEntityMixin implements PlayerDataAccessor {
    @Unique
    private int rkymod$modLevel = 1;
    @Unique
    private int rkymod$modEx = 0;
    @Unique
    private int rkymod$enchantmentPoints = 0;

    @Inject(method = "writeCustomDataToNbt", at = @At("HEAD"))
    private void writeCustomDataToNbt(NbtCompound nbt, CallbackInfo ci) {
        nbt.putInt("rkymod:modLevel", rkymod$modLevel);
        nbt.putInt("rkymod:modEx", rkymod$modEx);
        nbt.putInt("rkymod:enchantmentPoints", rkymod$enchantmentPoints);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("HEAD"))
    private void readCustomDataFromNbt(NbtCompound nbt, CallbackInfo ci) {
        if (nbt.contains("rkymod:modLevel")) {
            this.rkymod$modLevel = nbt.getInt("rkymod:modLevel");
            this.rkymod$modEx = nbt.getInt("rkymod:modEx");
            this.rkymod$enchantmentPoints = nbt.getInt("rkymod:enchantmentPoints");
        }
    }

    @Override
    public int rkymod$getModLevel() { return rkymod$modLevel; }
    
    @Override
    public void rkymod$setModLevel(int val) { 
        rkymod$modLevel = val; 
        rkymod$sync(); 
    }

    @Override
    public int rkymod$getModEx() { return rkymod$modEx; }
    
    @Override
    public void rkymod$setModEx(int val) { 
        rkymod$modEx = val; 
        rkymod$sync(); 
    }

    @Override
    public int rkymod$getEnchantmentPoints() { return rkymod$enchantmentPoints; }
    
    @Override
    public void rkymod$setEnchantmentPoints(int val) { 
        rkymod$enchantmentPoints = val; 
        rkymod$sync(); 
    }

    @Override
    public void rkymod$sync() {
        Object self = this;
        if (self instanceof ServerPlayerEntity serverPlayer) {
            ServerPlayNetworking.send(serverPlayer, new SyncPlayerDataPayload(rkymod$modLevel, rkymod$modEx, rkymod$enchantmentPoints));
        }
    }
}
