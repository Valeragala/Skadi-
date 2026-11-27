package dev.dimasik.client.system.render;

import dev.dimasik.client.system.scripting.LuaRuntime;
import dev.dimasik.client.system.scripting.LuaScriptManager;


import java.io.IOException;
import java.util.ArrayList;

public class ItemFeatureRenderer {
   public static ArrayList<LuaRuntime> f_33268 = new ArrayList<>();
   public static ArrayList<LuaRuntime> f_33269 = new ArrayList<>();
   public static ArrayList<LuaRuntime> f_33270 = new ArrayList<>();
   public static ArrayList<LuaScriptManager> f_33271 = new ArrayList<>();
   public static LuaRuntime f_33272;
   public static LuaRuntime f_33273;
   public static LuaRuntime f_33274;
   public static LuaScriptManager f_33275;
   private static final String f_33276 = "return";
   private static final String f_33277 = "return";
   private static final String f_33278 = "return";
   private static final String f_33279 = "return";

   static {
      try {
         f_33272 = new LuaRuntime(f_33276);
         f_33273 = new LuaRuntime(f_33277);
         f_33274 = new LuaRuntime(f_33278);
         f_33275 = new LuaScriptManager(f_33279);
      } catch (IOException var1) {
         throw new RuntimeException(var1);
      }
   }
}
