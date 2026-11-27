package dev.dimasik.client.system.animation;

import dev.dimasik.client.system.scripting.LuaExposed;

public class EaseInQuartComponent {
   private static final double f_18716 = 1.70158F;
   private static final double f_18717 = 1.525F;
   private static final double f_18718 = 0.5;
   private static final double f_18719 = 2.0;
   private static final double f_18720 = 2.0;
   private static final double f_18721 = 2.0;
   private static final double f_18722 = 2.0;
   private static final double f_18723 = 2.0;
   private static final double f_18724 = 2.0;
   private static final double f_18725 = 2.0;
   private static final double f_18726 = 2.0;
   private static final double f_18727 = 2.0;
   private static final double f_18728 = 2.0;
   private static final double f_18729 = 2.0;
   private static final double f_18730 = Math.PI;
   private static final double f_18731 = 2.0;
   private static final double f_18732 = Math.PI;
   private static final double f_18733 = 2.0;
   private static final double f_18734 = Math.PI;
   private static final double f_18735 = 2.0;
   private static final double f_18736 = 0.5;
   private static final double f_18737 = 2.0;
   private static final double f_18738 = -2.0;
   private static final double f_18739 = 2.0;
   private static final double f_18740 = 2.0;
   private static final double f_18741 = 2.0;
   private static final double f_18742 = 3.0;
   private static final double f_18743 = 0.5;
   private static final double f_18744 = 4.0;
   private static final double f_18745 = -2.0;
   private static final double f_18746 = 2.0;
   private static final double f_18747 = 3.0;
   private static final double f_18748 = 2.0;
   private static final double f_18749 = 4.0;
   private static final double f_18750 = 0.5;
   private static final double f_18751 = 8.0;
   private static final double f_18752 = -2.0;
   private static final double f_18753 = 2.0;
   private static final double f_18754 = 4.0;
   private static final double f_18755 = 2.0;
   private static final double f_18756 = 5.0;
   private static final double f_18757 = 0.5;
   private static final double f_18758 = 16.0;
   private static final double f_18759 = -2.0;
   private static final double f_18760 = 2.0;
   private static final double f_18761 = 5.0;
   private static final double f_18762 = 2.0;
   private static final double f_18763 = 2.0;
   private static final double f_18764 = 10.0;
   private static final double f_18765 = 10.0;
   private static final double f_18766 = 2.0;
   private static final double f_18767 = -10.0;
   private static final double f_18768 = 0.5;
   private static final double f_18769 = 2.0;
   private static final double f_18770 = 20.0;
   private static final double f_18771 = 10.0;
   private static final double f_18772 = 2.0;
   private static final double f_18773 = 2.0;
   private static final double f_18774 = 2.0;
   private static final double f_18775 = -20.0;
   private static final double f_18776 = 10.0;
   private static final double f_18777 = 2.0;
   private static final double f_18778 = 2.0;
   private static final double f_18779 = 2.0;
   private static final double f_18780 = 0.5;
   private static final double f_18781 = 2.0;
   private static final double f_18782 = 2.0;
   private static final double f_18783 = 2.0;
   private static final double f_18784 = -2.0;
   private static final double f_18785 = 2.0;
   private static final double f_18786 = 2.0;
   private static final double f_18787 = 2.0;
   private static final double f_18788 = 1.70158F;
   private static final double f_18789 = 1.70158F;
   private static final double f_18790 = 3.0;
   private static final double f_18791 = 2.0;
   private static final double f_18792 = Math.PI * 2.0 / 3.0;
   private static final double f_18793 = 2.0;
   private static final double f_18794 = 10.0;
   private static final double f_18795 = 10.0;
   private static final double f_18796 = 10.0;
   private static final double f_18797 = 10.75;
   private static final double f_18798 = Math.PI * 2.0 / 3.0;
   private static final double f_18799 = 2.0;
   private static final double f_18800 = -10.0;
   private static final double f_18801 = 10.0;
   private static final double f_18802 = 0.75;
   private static final double f_18803 = Math.PI * 4.0 / 9.0;
   private static final double f_18804 = 0.5;
   private static final double f_18805 = 2.0;
   private static final double f_18806 = 20.0;
   private static final double f_18807 = 10.0;
   private static final double f_18808 = 20.0;
   private static final double f_18809 = 11.125;
   private static final double f_18810 = 2.0;
   private static final double f_18811 = 2.0;
   private static final double f_18812 = -20.0;
   private static final double f_18813 = 10.0;
   private static final double f_18814 = 20.0;
   private static final double f_18815 = 11.125;
   private static final double f_18816 = 2.0;
   private static final double f_18817 = 7.5625;
   private static final double f_18818 = 2.75;
   private static final double f_18819 = 2.0;
   private static final double f_18820 = 1.5;
   private static final double f_18821 = 0.75;
   private static final double f_18822 = 2.5;
   private static final double f_18823 = 2.25;
   private static final double f_18824 = 0.9375;
   private static final double f_18825 = 2.625;
   private static final double f_18826 = 0.984375;
   private static final double f_18827 = 0.5;
   private static final double f_18828 = 2.0;
   private static final double f_18829 = 2.0;
   private static final double f_18830 = 2.0;
   private static final double f_18831 = 2.0;
   private static final double f_18832 = 3.0;
   private static final double f_18833 = 2.0;

   @LuaExposed("easeInQuart")
   public double m_6258(double var1) {
      return var1 * var1 * var1 * var1;
   }

   @LuaExposed
   public double m_6259(double var1) {
      return 1.0 - Math.pow(1.0 - var1, f_18742);
   }

   @LuaExposed
   public double m_6260(double var1) {
      return 1.0 - Math.sqrt(1.0 - Math.pow(var1, f_18778));
   }

   @LuaExposed
   public double m_6261(double var1) {
      return var1 * var1 * var1 * var1 * var1;
   }

   @LuaExposed
   public double m_6262(double var1) {
      return var1 == 0.0 ? 0.0 : Math.pow(f_18763, f_18764 * var1 - f_18765);
   }

   @LuaExposed("easeInOutBack")
   public double m_6263(double var1) {
      double var3 = f_18716;
      double var5 = var3 * f_18717;
      return var1 < f_18718
         ? Math.pow(f_18719 * var1, f_18720) * ((var5 + 1.0) * f_18721 * var1 - var5) / f_18722
         : (Math.pow(f_18723 * var1 - f_18724, f_18725) * ((var5 + 1.0) * (var1 * f_18726 - f_18727) + var5) + f_18728) / f_18729;
   }

   @LuaExposed
   public double m_6264(double var1) {
      return var1 < f_18757 ? f_18758 * var1 * var1 * var1 * var1 * var1 : 1.0 - Math.pow(f_18759 * var1 + f_18760, f_18761) / f_18762;
   }

   @LuaExposed("easeInSine")
   public double m_6265(double var1) {
      return 1.0 - Math.cos(var1 * f_18730 / f_18731);
   }

   @LuaExposed
   public double m_6266(double var1) {
      return var1 < f_18827 ? (1.0 - this.m_6278(1.0 - f_18828 * var1)) / f_18829 : (1.0 + this.m_6278(f_18830 * var1 - 1.0)) / f_18831;
   }

   @LuaExposed("easeOutQuart")
   public double m_6267(double var1) {
      return 1.0 - Math.pow(1.0 - var1, f_18749);
   }

   @LuaExposed("cubicEase")
   public double m_6268(double var1) {
      return var1 * var1 * (f_18832 - f_18833 * var1);
   }

   @LuaExposed("easeOutBack")
   public double m_6269(double var1) {
      double var3 = f_18789;
      double var5 = var3 + 1.0;
      return 1.0 + var5 * Math.pow(var1 - 1.0, f_18790) + var3 * Math.pow(var1 - 1.0, f_18791);
   }

   @LuaExposed
   public double m_6270(double var1) {
      return Math.sin(var1 * f_18732 / f_18733);
   }

   @LuaExposed
   public double m_6271(double var1) {
      double var3 = f_18792;
      return var1 == 0.0 ? 0.0 : (var1 == 1.0 ? 1.0 : -Math.pow(f_18793, f_18794 * var1 - f_18795) * Math.sin((var1 * f_18796 - f_18797) * var3));
   }

   @LuaExposed
   public double m_6272(double var1) {
      double var3 = f_18803;
      if (var1 == 0.0) {
         return 0.0;
      } else if (var1 == 1.0) {
         return 1.0;
      } else {
         return var1 < f_18804
            ? -(Math.pow(f_18805, f_18806 * var1 - f_18807) * Math.sin((f_18808 * var1 - f_18809) * var3)) / f_18810
            : Math.pow(f_18811, f_18812 * var1 + f_18813) * Math.sin((f_18814 * var1 - f_18815) * var3) / f_18816 + 1.0;
      }
   }

   @LuaExposed
   public double m_6273(double var1) {
      return var1 < f_18736 ? f_18737 * var1 * var1 : 1.0 - Math.pow(f_18738 * var1 + f_18739, f_18740) / f_18741;
   }

   @LuaExposed("easeInOutSine")
   public double m_6274(double var1) {
      return -(Math.cos(f_18734 * var1) - 1.0) / f_18735;
   }

   @LuaExposed
   public double m_6275(double var1) {
      return var1 == 1.0 ? 1.0 : 1.0 - Math.pow(f_18766, f_18767 * var1);
   }

   @LuaExposed
   public double m_6276(double var1) {
      return var1 < f_18780
         ? (1.0 - Math.sqrt(1.0 - Math.pow(f_18781 * var1, f_18782))) / f_18783
         : (Math.sqrt(1.0 - Math.pow(f_18784 * var1 + f_18785, f_18786)) + 1.0) / f_18787;
   }

   @LuaExposed("easeInBack")
   public double m_6277(double var1) {
      double var3 = f_18788;
      double var5 = var3 + 1.0;
      return var5 * var1 * var1 * var1 - var3 * var1 * var1;
   }

   @LuaExposed
   public double m_6278(double var1) {
      double var3 = f_18817;
      double var5 = f_18818;
      if (var1 < 1.0 / var5) {
         return var3 * var1 * var1;
      } else if (var1 < f_18819 / var5) {
         var1 -= f_18820 / var5;
         return var3 * var1 * var1 + f_18821;
      } else if (var1 < f_18822 / var5) {
         var1 -= f_18823 / var5;
         return var3 * var1 * var1 + f_18824;
      } else {
         var1 -= f_18825 / var5;
         return var3 * var1 * var1 + f_18826;
      }
   }

   @LuaExposed
   public double m_6279(double var1) {
      return var1 * var1 * var1;
   }

   @LuaExposed
   public double m_6280(double var1) {
      return 1.0 - (1.0 - var1) * (1.0 - var1);
   }

   @LuaExposed
   public double m_6281(double var1) {
      return var1 * var1;
   }

   @LuaExposed
   public double m_6282(double var1) {
      return var1 < f_18743 ? f_18744 * var1 * var1 * var1 : 1.0 - Math.pow(f_18745 * var1 + f_18746, f_18747) / f_18748;
   }

   @LuaExposed
   public double m_6283(double var1) {
      return Math.sqrt(1.0 - Math.pow(var1 - 1.0, f_18779));
   }

   @LuaExposed
   public double m_6284(double var1) {
      double var3 = f_18798;
      return var1 == 0.0 ? 0.0 : (var1 == 1.0 ? 1.0 : Math.pow(f_18799, f_18800 * var1) * Math.sin((var1 * f_18801 - f_18802) * var3) + 1.0);
   }

   @LuaExposed
   public double m_6285(double var1) {
      return 1.0 - this.m_6278(1.0 - var1);
   }

   @LuaExposed
   public double m_6286(double var1) {
      return var1 < f_18750 ? f_18751 * var1 * var1 * var1 * var1 : 1.0 - Math.pow(f_18752 * var1 + f_18753, f_18754) / f_18755;
   }

   @LuaExposed
   public double m_6287(double var1) {
      return 1.0 - Math.pow(1.0 - var1, f_18756);
   }

   @LuaExposed("easeInOutExpo")
   public double m_6288(double var1) {
      if (var1 == 0.0) {
         return 0.0;
      } else if (var1 == 1.0) {
         return 1.0;
      } else {
         return var1 < f_18768 ? Math.pow(f_18769, f_18770 * var1 - f_18771) / f_18772 : (f_18773 - Math.pow(f_18774, f_18775 * var1 + f_18776)) / f_18777;
      }
   }
}
