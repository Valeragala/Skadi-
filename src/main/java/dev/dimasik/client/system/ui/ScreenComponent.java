package dev.dimasik.client.system.ui;


public class ScreenComponent {
   public static final double f_2279 = 1.70158;
   public static final double f_2280 = 2.5949095;
   public static final double f_2281 = 2.70158;
   public static final double f_2282 = Math.PI * 2.0 / 3.0;
   public static final double f_2283 = Math.PI * 4.0 / 9.0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2284 = var0 -> (float)(
      1.0 - Math.cos(var0 * ScreenComponent.f_2413 / ScreenComponent.f_2414)
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2285 = var0 -> (float)Math.sin(
      var0 * ScreenComponent.f_2411 / ScreenComponent.f_2412
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2286 = var0 -> (float)(
      -(Math.cos(ScreenComponent.f_2409 * var0) - 1.0) / ScreenComponent.f_2410
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2287 = var0 -> (float)(1.0 - Math.sqrt(1.0 - Math.pow(var0, ScreenComponent.f_2408)));
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2288 = var0 -> (float)Math.sqrt(1.0 - Math.pow(var0 - 1.0, ScreenComponent.f_2407));
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2289 = var0 -> (float)(
      var0 < ScreenComponent.f_2399
         ? (1.0 - Math.sqrt(1.0 - Math.pow(ScreenComponent.f_2400 * var0, ScreenComponent.f_2401))) / ScreenComponent.f_2402
         : (Math.sqrt(1.0 - Math.pow(ScreenComponent.f_2403 * var0 + ScreenComponent.f_2404, ScreenComponent.f_2405)) + 1.0)
            / ScreenComponent.f_2406
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2290 = var0 -> var0 != 0.0 && var0 != 1.0
      ? (float)(
         Math.pow(ScreenComponent.f_2393, ScreenComponent.f_2394 * var0 - ScreenComponent.f_2395)
            * Math.sin((var0 * ScreenComponent.f_2396 - ScreenComponent.f_2397) * ScreenComponent.f_2398)
      )
      : var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2291 = var0 -> var0 != 0.0 && var0 != 1.0
      ? (float)(
         Math.pow(ScreenComponent.f_2388, ScreenComponent.f_2389 * var0)
               * Math.sin((var0 * ScreenComponent.f_2390 - ScreenComponent.f_2391) * ScreenComponent.f_2392)
            + 1.0
      )
      : var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2292 = var0 -> var0 != 0.0 && var0 != 1.0
      ? (float)(
         var0 < ScreenComponent.f_2373
            ? -(
                  Math.pow(ScreenComponent.f_2374, ScreenComponent.f_2375 * var0 - ScreenComponent.f_2376)
                     * Math.sin((ScreenComponent.f_2377 * var0 - ScreenComponent.f_2378) * ScreenComponent.f_2379)
               )
               / ScreenComponent.f_2380
            : Math.pow(ScreenComponent.f_2381, ScreenComponent.f_2382 * var0 + ScreenComponent.f_2383)
                  * Math.sin((ScreenComponent.f_2384 * var0 - ScreenComponent.f_2385) * ScreenComponent.f_2386)
                  / ScreenComponent.f_2387
               + 1.0
      )
      : var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2293 = var0 -> var0 != 0.0
      ? (float)Math.pow(ScreenComponent.f_2370, ScreenComponent.f_2371 * var0 - ScreenComponent.f_2372)
      : var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2294 = var0 -> var0 != 1.0
      ? (float)(1.0 - Math.pow(ScreenComponent.f_2368, ScreenComponent.f_2369 * var0))
      : var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2295 = var0 -> var0 != 0.0 && var0 != 1.0
      ? (float)(
         var0 < ScreenComponent.f_2358
            ? Math.pow(ScreenComponent.f_2359, ScreenComponent.f_2360 * var0 - ScreenComponent.f_2361) / ScreenComponent.f_2362
            : (ScreenComponent.f_2363 - Math.pow(ScreenComponent.f_2364, ScreenComponent.f_2365 * var0 + ScreenComponent.f_2366))
               / ScreenComponent.f_2367
      )
      : var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2296 = var0 -> (float)(
      ScreenComponent.f_2354 * Math.pow(var0, ScreenComponent.f_2355)
         - ScreenComponent.f_2356 * Math.pow(var0, ScreenComponent.f_2357)
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2297 = var0 -> (float)(
      1.0
         + ScreenComponent.f_2350 * Math.pow(var0 - 1.0, ScreenComponent.f_2351)
         + ScreenComponent.f_2352 * Math.pow(var0 - 1.0, ScreenComponent.f_2353)
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2298 = var0 -> var0;
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2299 = var0 -> (float)(
      var0 < ScreenComponent.f_2335
         ? Math.pow(ScreenComponent.f_2336 * var0, ScreenComponent.f_2337)
            * (ScreenComponent.f_2338 * var0 - ScreenComponent.f_2339)
            / ScreenComponent.f_2340
         : (
               Math.pow(ScreenComponent.f_2341 * var0 - ScreenComponent.f_2342, ScreenComponent.f_2343)
                     * (ScreenComponent.f_2344 * (var0 * ScreenComponent.f_2345 - ScreenComponent.f_2346) + ScreenComponent.f_2347)
                  + ScreenComponent.f_2348
            )
            / ScreenComponent.f_2349
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2300 = var0 -> {
      float var1 = ScreenComponent.f_2321;
      float var2 = ScreenComponent.f_2322;
      if (var0 < 1.0 / var2) {
         return (float)(var1 * Math.pow(var0, ScreenComponent.f_2323));
      } else {
         return var0 < ScreenComponent.f_2324 / var2
            ? (float)(var1 * Math.pow(var0 - ScreenComponent.f_2325 / var2, ScreenComponent.f_2326) + ScreenComponent.f_2327)
            : (float)(
               var0 < ScreenComponent.f_2328 / var2
                  ? var1 * Math.pow(var0 - ScreenComponent.f_2329 / var2, ScreenComponent.f_2330) + ScreenComponent.f_2331
                  : var1 * Math.pow(var0 - ScreenComponent.f_2332 / var2, ScreenComponent.f_2333) + ScreenComponent.f_2334
            );
      }
   };
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2301 = var0 -> (float)(1.0 - f_2300.m_1432((float)(1.0 - var0)));
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2302 = var0 -> (float)(
      var0 < ScreenComponent.f_2316
         ? (1.0 - f_2300.m_1432((float)(1.0 - ScreenComponent.f_2317 * var0))) / ScreenComponent.f_2318
         : (1.0 + f_2300.m_1432((float)(ScreenComponent.f_2319 * var0 - 1.0))) / ScreenComponent.f_2320
   );
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2303 = var0 -> var0 < ScreenComponent.f_2311
      ? ScreenComponent.f_2312 * var0 * var0 * var0 * var0 * var0
      : (float)(1.0 - Math.pow(ScreenComponent.f_2313 * var0 + 2.0F, ScreenComponent.f_2314) / ScreenComponent.f_2315);
   public static final ScreenComponent.BsATJwRDU1ox4gC3 f_2304 = var0 -> (float)(
      var0 < ScreenComponent.f_2305
         ? ScreenComponent.f_2306 * var0 * var0 * var0
         : (var0 - 1.0)
               * (ScreenComponent.f_2307 * var0 - ScreenComponent.f_2308)
               * (ScreenComponent.f_2309 * var0 - ScreenComponent.f_2310)
            + 1.0
   );
   private static final double f_2305 = 0.5;
   private static final double f_2306 = 4.0;
   private static final double f_2307 = 2.0;
   private static final double f_2308 = 2.0;
   private static final double f_2309 = 2.0;
   private static final double f_2310 = 2.0;
   private static final double f_2311 = 0.5;
   private static final float f_2312 = 16.0F;
   private static final float f_2313 = -2.0F;
   private static final double f_2314 = 5.0;
   private static final double f_2315 = 2.0;
   private static final double f_2316 = 0.5;
   private static final double f_2317 = 2.0;
   private static final double f_2318 = 2.0;
   private static final double f_2319 = 2.0;
   private static final double f_2320 = 2.0;
   private static final float f_2321 = 7.5625F;
   private static final float f_2322 = 2.75F;
   private static final double f_2323 = 2.0;
   private static final double f_2324 = 2.0;
   private static final double f_2325 = 1.5;
   private static final double f_2326 = 2.0;
   private static final double f_2327 = 0.75;
   private static final double f_2328 = 2.5;
   private static final double f_2329 = 2.25;
   private static final double f_2330 = 2.0;
   private static final double f_2331 = 0.9375;
   private static final double f_2332 = 2.625;
   private static final double f_2333 = 2.0;
   private static final double f_2334 = 0.984375;
   private static final double f_2335 = 0.5;
   private static final double f_2336 = 2.0;
   private static final double f_2337 = 2.0;
   private static final double f_2338 = 7.189819;
   private static final double f_2339 = 2.5949095;
   private static final double f_2340 = 2.0;
   private static final double f_2341 = 2.0;
   private static final double f_2342 = 2.0;
   private static final double f_2343 = 2.0;
   private static final double f_2344 = 3.5949095;
   private static final double f_2345 = 2.0;
   private static final double f_2346 = 2.0;
   private static final double f_2347 = 2.5949095;
   private static final double f_2348 = 2.0;
   private static final double f_2349 = 2.0;
   private static final double f_2350 = 2.70158;
   private static final double f_2351 = 3.0;
   private static final double f_2352 = 1.70158;
   private static final double f_2353 = 2.0;
   private static final double f_2354 = 2.70158;
   private static final double f_2355 = 3.0;
   private static final double f_2356 = 1.70158;
   private static final double f_2357 = 2.0;
   private static final double f_2358 = 0.5;
   private static final double f_2359 = 2.0;
   private static final double f_2360 = 20.0;
   private static final double f_2361 = 10.0;
   private static final double f_2362 = 2.0;
   private static final double f_2363 = 2.0;
   private static final double f_2364 = 2.0;
   private static final double f_2365 = -20.0;
   private static final double f_2366 = 10.0;
   private static final double f_2367 = 2.0;
   private static final double f_2368 = 2.0;
   private static final double f_2369 = -10.0;
   private static final double f_2370 = 2.0;
   private static final double f_2371 = 10.0;
   private static final double f_2372 = 10.0;
   private static final double f_2373 = 0.5;
   private static final double f_2374 = 2.0;
   private static final double f_2375 = 20.0;
   private static final double f_2376 = 10.0;
   private static final double f_2377 = 20.0;
   private static final double f_2378 = 11.125;
   private static final double f_2379 = Math.PI * 4.0 / 9.0;
   private static final double f_2380 = 2.0;
   private static final double f_2381 = 2.0;
   private static final double f_2382 = -20.0;
   private static final double f_2383 = 10.0;
   private static final double f_2384 = 20.0;
   private static final double f_2385 = 11.125;
   private static final double f_2386 = Math.PI * 4.0 / 9.0;
   private static final double f_2387 = 2.0;
   private static final double f_2388 = 2.0;
   private static final double f_2389 = -10.0;
   private static final double f_2390 = 10.0;
   private static final double f_2391 = 0.75;
   private static final double f_2392 = Math.PI * 2.0 / 3.0;
   private static final double f_2393 = -2.0;
   private static final double f_2394 = 10.0;
   private static final double f_2395 = 10.0;
   private static final double f_2396 = 10.0;
   private static final double f_2397 = 10.75;
   private static final double f_2398 = Math.PI * 2.0 / 3.0;
   private static final double f_2399 = 0.5;
   private static final double f_2400 = 2.0;
   private static final double f_2401 = 2.0;
   private static final double f_2402 = 2.0;
   private static final double f_2403 = -2.0;
   private static final double f_2404 = 2.0;
   private static final double f_2405 = 2.0;
   private static final double f_2406 = 2.0;
   private static final double f_2407 = 2.0;
   private static final double f_2408 = 2.0;
   private static final double f_2409 = Math.PI;
   private static final double f_2410 = 2.0;
   private static final double f_2411 = Math.PI;
   private static final double f_2412 = 2.0;
   private static final double f_2413 = Math.PI;
   private static final double f_2414 = 2.0;

   @FunctionalInterface
   public interface BsATJwRDU1ox4gC3 {
      float m_1432(float var1);
   }
}
