package dev.dimasik.client.ui.screen;

/**
 * Геометрия и состояние окна ClickGUI, которые нужны встроенным панелям
 * (AutoBuy, Cosmetics, Themes, Bots, BaseFinder). Реализуется и классическим меню
 * ({@link Screen_8}), и новым стилем ({@link NeoClickGuiScreen}),
 * благодаря чему одни и те же панели работают в обоих интерфейсах.
 */
public interface ClickGuiHost {
   void openBaseFinder();

   void openEntityEsp1Editor(dev.dimasik.client.module.render.EntityESP module);

   float getGuiX();

   float getGuiY();

   float getGuiWidth();

   float getGuiHeight();

   float getSidebarWidth();

   float getModuleViewportX();

   float getModuleViewportWidth();

   float getModuleViewportHeight();

   /** Текущая прокрутка содержимого. Ноль — верх, отрицательные значения — ниже. */
   float getGuiScroll();

   /** Масштаб окна без анимации открытия: по нему текст подгоняется под пиксели экрана. */
   float getTextScale();

   float getGuiAlpha();

   float getSidebarLabelAlpha();

   float getLayoutOffset(int index);

   float getLayoutContentAlpha(int index);

   float getSearchOverlayAlpha();

   boolean isUnderSearch(float x, float y, float width, float height);

   void resetGuiScroll();
}
