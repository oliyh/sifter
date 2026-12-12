package com.sifter.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.npc.Npc;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.phys.AABB;


public class SifterEntity extends PathfinderMob implements Npc, Merchant {
    
	// Wardens within this many blocks get provoked, once per second, for this
	// much anger each time. A warden turns "agitated" at 40 anger and
	// "angry" (starts attacking) at 80, so three pulses is enough.
	private static final int WARDEN_PROVOKE_RANGE = 24;
	private static final int WARDEN_PROVOKE_INTERVAL = 20;
	private static final int WARDEN_PROVOKE_ANGER = 35;

	// How often (in ticks) to look for sculk, and how far to look. Looking
	// is slow, so it's every 5 seconds; the range matches MineSculkGoal's.
	private static final int SCULK_CHECK_INTERVAL = 100;
	private static final int SCULK_SEARCH_RANGE = 30;
	// How close counts as "at home", in blocks.
	private static final double HOME_REACH = 3.0;
	// Re-evaluating the home's status is cheap, so it's done more often.
	private static final int HOME_STATUS_INTERVAL = 20;

    // The constructor: code that runs once, the moment a new Sifter is
	// created. Minecraft calls this itself - we never call "new
	// SifterEntity(...)" directly.
    public SifterEntity(EntityType<? extends SifterEntity> type, Level level) {
		super(type, level);
	}

	// Where this Sifter is in the life of its home, and where that home is.
	// Lives on the entity (not a goal) because goals are recreated on load,
	// but the entity's saved data survives.
	private HomeStatus homeStatus = HomeStatus.NO_HOME;
	private BlockPos homePos;
	// The latest answer to "is there sculk within reach?". Starts true so a
	// brand-new Sifter doesn't assume the worst before its first look.
	private boolean sculkNearby = true;
	// Merchant requires us to keep track of these two bits of state
	// ourselves - who's currently trading with us, and our trade list.
	private Player tradingPlayer;
	private final MerchantOffers offers = new MerchantOffers();
	private int villagerXp;

	public HomeStatus getHomeStatus() {
		return homeStatus;
	}

	public BlockPos getHomePos() {
		return homePos;
	}

	public boolean isSculkNearby() {
		return sculkNearby;
	}

	// Called by BuildHomeGoal once the blocks are down.
	public void moveIn(BlockPos anchor) {
		this.homePos = anchor;
		this.homeStatus = HomeStatus.LIVED_IN;
	}

	public boolean isAtHome() {
		return homePos != null && homePos.closerThan(this.blockPosition(), HOME_REACH);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putString("HomeStatus", homeStatus.name());
		if (homePos != null) {
			tag.put("HomePos", NbtUtils.writeBlockPos(homePos));
		}
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		if (tag.contains("HomeStatus")) {
			homeStatus = HomeStatus.valueOf(tag.getString("HomeStatus"));
		} else if (tag.getBoolean("HomeBuilt")) {
			// A Sifter saved before Phase 10 only knew "built or not".
			homeStatus = HomeStatus.LIVED_IN;
		}
		homePos = NbtUtils.readBlockPos(tag, "HomePos").orElse(null);
	}

    // Every mob type must declare its starting stats. 20 health = 10 hearts,
	// same as a player. 0.25 movement speed matches a pig.
	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes()
			.add(Attributes.MAX_HEALTH, 20.0)
			.add(Attributes.MOVEMENT_SPEED, 0.35);
	}

    // Called once when the Sifter spawns. We give it a short list of
	// "goals" - behaviours it's allowed to choose between. Lower priority
	// numbers run first.
	@Override
	protected void registerGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		this.goalSelector.addGoal(0, new BuildHomeGoal(this));
		this.goalSelector.addGoal(1, new MineSculkGoal(this, 1.0, 30));
		this.goalSelector.addGoal(2, new GoHomeGoal(this, 1.0));
		this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 5.0F));
		this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
	}

	// Right-click handling: if a player (not a spectator) right-clicks us,
	// open the trading screen instead of the usual "attack" interaction.
	@Override
	protected InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (!this.level().isClientSide && !player.isSpectator()) {
			this.setTradingPlayer(player);
			this.openTradingScreen(player, this.getDisplayName(), 1);
		}
		return InteractionResult.sidedSuccess(this.level().isClientSide);
	}

		// --- Merchant interface: the bits Minecraft needs to run a trade ---

	@Override
	public void setTradingPlayer(Player player) {
		this.tradingPlayer = player;
	}

	@Override
	public Player getTradingPlayer() {
		return this.tradingPlayer;
	}

	@Override
	public MerchantOffers getOffers() {
		if (this.offers.isEmpty()) {
			// TradePricing decides *what* the trades are (tested in
			// TradePricingTest). Here we turn that plain data into the
			// real Items a trade needs - which only works with the game
			// actually running.
			this.offers.add(new MerchantOffer(
				new ItemCost(Items.EMERALD, TradePricing.OFFERS.get(0).emeraldCost()),
				new ItemStack(Items.SCULK),
				TradePricing.OFFERS.get(0).maxUses(),
				5,
				0.05F));
			this.offers.add(new MerchantOffer(
				new ItemCost(Items.EMERALD, TradePricing.OFFERS.get(1).emeraldCost()),
				new ItemStack(Items.SCULK_CATALYST),
				TradePricing.OFFERS.get(1).maxUses(),
				10,
				0.05F));
			this.offers.add(new MerchantOffer(
				new ItemCost(Items.EMERALD, TradePricing.OFFERS.get(2).emeraldCost()),
				new ItemStack(Items.SCULK_VEIN),
				TradePricing.OFFERS.get(2).maxUses(),
				15,
				0.05F));
		}
		return this.offers;
	}

	@Override
	public void overrideOffers(MerchantOffers offers) {
		this.offers.clear();
		this.offers.addAll(offers);
	}

	@Override
	public void notifyTrade(MerchantOffer offer) {
		offer.increaseUses();
		this.playSound(this.getNotifyTradeSound(), 1.0F, 1.0F);
	}

	@Override
	public void notifyTradeUpdated(ItemStack stack) {
		// Nothing extra to do when the player is just holding an item up
		// to a trade slot - only a completed trade (notifyTrade) matters
		// to us.
	}

	@Override
	public int getVillagerXp() {
		return this.villagerXp;
	}

	@Override
	public void overrideXp(int xp) {
		this.villagerXp = xp;
	}

	@Override
	public boolean showProgressBar() {
		return true;
	}

	@Override
	public SoundEvent getNotifyTradeSound() {
		return SoundEvents.SPIDER_AMBIENT;
	}

	@Override
	public boolean isClientSide() {
		return this.level().isClientSide();
	}

	public void blockMined(BlockState block) {
		if (!this.offers.isEmpty()) {
			if (block.is(Blocks.SCULK)) {
				this.offers.get(0).resetUses();
			} else if (block.is(Blocks.SCULK_CATALYST)) {
				this.offers.get(1).resetUses();
			} else if (block.is(Blocks.SCULK_VEIN)) {
				this.offers.get(2).resetUses();
			} else {
				// not a block that we can trade, so ignore
			}
		}
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();

		if (TickTimer.isDue(this.tickCount, WARDEN_PROVOKE_INTERVAL)) {
			provokeNearbyWardens();
		}

		if (TickTimer.isDue(this.tickCount, SCULK_CHECK_INTERVAL)) {
			sculkNearby = SculkBlocks.isNear(this.level(), this.blockPosition(), SCULK_SEARCH_RANGE);
		}

		if (TickTimer.isDue(this.tickCount, HOME_STATUS_INTERVAL)) {
			updateHomeStatus();
		}
	}

	// Look in a box around us for Wardens, and make each one angrier at us.
	// Wardens already track anger per target - we're just adding ourselves
	// to the list of things they're angry at.
	private void provokeNearbyWardens() {
		AABB searchBox = this.getBoundingBox().inflate(WARDEN_PROVOKE_RANGE);
		for (Warden warden : this.level().getEntitiesOfClass(Warden.class, searchBox)) {
			warden.increaseAngerAt(this, WARDEN_PROVOKE_ANGER, true);
		}
	}

	// Ask HomeLifecycle what should happen next, and if the home has just
	// been given up on, take the bed and the sapling away.
	private void updateHomeStatus() {
		HomeStatus before = homeStatus;
		homeStatus = HomeLifecycle.next(before, sculkNearby, isAtHome());

		if (before == HomeStatus.LIVED_IN && homeStatus == HomeStatus.ABANDONED) {
			AbandonedHome.strip(this.level(), homePos);
		}
	}

	// Mobs that spawn naturally normally vanish when you wander far away
	// (that's why you don't find old zombies from hours ago). A Sifter has a
	// home and a life to get on with, so it should stay put instead.
	@Override
	public boolean removeWhenFarAway(double distanceToClosestPlayer) {
		return false;
	}

}
