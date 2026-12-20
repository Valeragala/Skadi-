package dev.dimasik.verification;
import dev.dimasik.client.module.misc.DoubleJoin;
import dev.dimasik.client.system.doublejoin.*;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import java.net.*;
/** A real vanilla client as PC 2: boss bar, waypoint and painting created before the guest, updated after. */
public class DoubleJoinSmoke implements FabricClientGameTest {
 static void set(String name,Object o) throws Exception {
  var field=DoubleJoin.class.getDeclaredField(name); field.setAccessible(true); field.set(null,o);
 }
 static final java.util.UUID WP = new java.util.UUID(1, 2);
 static void waypoint(net.minecraft.server.MinecraftServer server, net.minecraft.network.protocol.Packet<?> packet) {
  server.getPlayerList().getPlayers().forEach(p -> p.connection.send(packet));
 }
 static String only = System.getenv().getOrDefault("DJ_CASE", "boss,waypoint,painting");
 public void runTest(ClientGameTestContext ctx) {
  try(var world=ctx.worldBuilder().create()){
   ctx.waitTicks(16);
   var server = world.getServer();
   if (only.contains("boss")) {
     server.runCommand("bossbar add t:hub \"Hub\"");
     server.runCommand("bossbar set t:hub max 100");
     server.runCommand("bossbar set t:hub players @a");
   }
   if (only.contains("waypoint")) {
     server.runOnServer(s -> waypoint(s, net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket.addWaypointPosition(WP, new net.minecraft.world.waypoints.Waypoint.Icon(), new net.minecraft.core.BlockPos(40, 0, 0))));
   }
   if (only.contains("painting")) {
     server.runCommand("execute at @p run fill ~-2 ~ ~4 ~2 ~4 ~4 minecraft:stone");
     server.runCommand("execute at @p run summon minecraft:painting ~ ~1 ~3 {facing:2b,variant:\"minecraft:kebab\"}");
     server.runCommand("execute at @p run summon minecraft:item_frame ~2 ~1 ~3 {Facing:2b}");
   }
   ctx.waitTicks(20);
   System.out.println("DJ HOST waypoints="+ctx.computeOnClient(mc->mc.getConnection().getWaypointManager().hasWaypoints())
     +" hanging="+ctx.computeOnClient(mc->{var s=new StringBuilder();for(var e:mc.level.entitiesForRendering()) if(e instanceof net.minecraft.world.entity.decoration.HangingEntity h)s.append(h.getType()).append(h.getDirection()).append(' ');return s.toString();}));
   var mod=ctx.computeOnClient(mc->(DoubleJoin)dev.dimasik.client.DimasikClient.m_9057().m_9049().m_2801().stream().filter(x->x instanceof DoubleJoin).findFirst().orElseThrow());
   var lan=ctx.computeOnClient(mc->{
     var state=((MirrorState.Source)mc.getConnection().getConnection()).doubleJoinState();
     var session=new LanSession(InetAddress.getByName("127.0.0.1"),state,mc.player.getGameProfile(),mc.level.registryAccess());
     set("connection",mc.getConnection());set("session",session);set("world",new MirrorWorld());
     mod.m_790(true);
     return session;
   });
   var root=new java.io.File("").getAbsoluteFile();
   while(root!=null && !new java.io.File(root,"build/dj/vanilla.args").isFile()) root=root.getParentFile();
   if(root==null) throw new AssertionError("build/dj/vanilla.args is missing");
   var dir=new java.io.File(root,"build/dj/vanilla");
   var process=new ProcessBuilder(System.getProperty("java.home")+"/bin/java.exe","@../vanilla.args",lan.invite())
       .directory(dir).redirectErrorStream(true).redirectOutput(new java.io.File(dir,"vanilla.log")).start();
   try {
     for (int i=0;i<300 && !lan.closed() && !lan.loaded() && process.isAlive();i++) { ctx.waitTicks(5); Thread.sleep(200); }
     if(!lan.loaded())throw new AssertionError("Vanilla did not enter, host status: "+lan.status()+" "+lan.error());
     System.out.println("DJ VANILLA WORLD LOADED "+lan.name());
     var guest = lan.guestIdentity();
     for (int round=0; round<4; round++) {
       if (round > 0) {
         ctx.runOnClient(mc->lan.pause());
         for (int i=0;i<60 && !lan.loaded();i++) { ctx.waitTicks(5); Thread.sleep(100); }
         if(!lan.loaded()) throw new AssertionError("no world after change, round "+round+" "+lan.error());
       }
       for (int i=1;i<=6;i++) {
         if (only.contains("boss")) {
           server.runCommand("bossbar set t:hub value "+(round*10+i));
           server.runCommand("bossbar set t:hub name \"Hub "+round+"."+i+"\"");
           server.runCommand("bossbar set t:hub color "+(i%2==0?"red":"blue"));
         }
         if (only.contains("waypoint")) {
           int x = 40 + round * 10 + i;
           server.runOnServer(s -> waypoint(s, net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket.updateWaypointPosition(WP, new net.minecraft.world.waypoints.Waypoint.Icon(), new net.minecraft.core.BlockPos(x, 0, 0))));
         }
         ctx.waitTicks(5); Thread.sleep(150);
       }
       if(!lan.connected() || lan.guestIdentity()!=guest) throw new AssertionError("PC2 DROPPED in round "+round+": "+lan.error());
       System.out.println("DJ ROUND PASS "+round);
     }
     System.out.println("DJ VANILLA PASS "+only);
   } finally {ctx.runOnClient(mc->mod.m_777());process.destroy();}
  }catch(Exception e){throw new RuntimeException(e);} finally { ((java.util.concurrent.ExecutorService)baritone.Baritone.getExecutor()).shutdownNow(); }
      ctx.runOnClient(mc -> {
         var title = new net.minecraft.client.gui.screens.TitleScreen();
         mc.gui.screen = title; title.added();
         title.init(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
      });
   }
}
