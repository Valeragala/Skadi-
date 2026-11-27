package dev.dimasik.client.module.combat;

import dev.dimasik.client.system.neural.NeuroAttackResult;
import dev.dimasik.client.system.rotation.NeuroRotation;
import dev.dimasik.client.system.rotation.HitboxAimPoint;
import dev.dimasik.client.system.rotation.FtTestRotation;
import dev.dimasik.client.system.rotation.FtNewRotation;
import dev.dimasik.client.system.rotation.HolyWorldRotation;
import dev.dimasik.client.system.rotation.zenith.ZenithAttackDelay;
import dev.dimasik.client.system.event.AntiServerSwapEvent;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

import dev.dimasik.client.system.neural.NeuroTraining;
import dev.dimasik.client.system.aura.MainBLTestCombatPolicy;
import dev.dimasik.client.system.inventory.ItemUseCoordinator;
import dev.dimasik.client.system.aura.LegitSprintReset;
import dev.dimasik.client.system.aura.ShieldBreakController;
import dev.dimasik.client.system.aura.ReverseKnockbackExperiment;
import dev.dimasik.mixin.MultiPlayerGameModeMixin;
import net.minecraft.world.effect.MobEffects;

import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import dev.dimasik.client.setting.impl.BooleanSetting;
import dev.dimasik.client.system.aura.MaxDamageManager;
import dev.dimasik.client.system.aura.MaxDamageSelection;
import dev.dimasik.client.system.aura.MaxDamageText;
import dev.dimasik.client.system.combat.AimbotEvent;
import dev.dimasik.client.system.combat.AimbotEvent2;
import dev.dimasik.client.system.combat.PvEvent;
import dev.dimasik.client.DimasikClient;
import dev.dimasik.client.manager.ModuleManager;
import dev.dimasik.client.module.Category;
import dev.dimasik.client.module.Module;
import dev.dimasik.client.setting.impl.CheckboxSetting;
import dev.dimasik.client.setting.impl.ColorSetting;
import dev.dimasik.client.setting.impl.ItemListSetting;
import dev.dimasik.client.setting.impl.MultiChoiceSetting;
import dev.dimasik.client.setting.impl.SliderSetting;
import dev.dimasik.client.system.core.ModuleEntry;
import dev.dimasik.client.system.combat.AimbotUtils;
import dev.dimasik.client.system.aura.AuraUtils;
import dev.dimasik.client.system.rotation.FuntimeSnapRotation;
import dev.dimasik.client.system.event.AhEvent;
import dev.dimasik.client.system.aura.AuraEvent;
import dev.dimasik.client.system.rotation.RotationManager;
import dev.dimasik.client.system.aura.AuraUtils3;
import dev.dimasik.client.system.combat.MaceUtil;
import dev.dimasik.client.system.ui.ThemeEditor;
import dev.dimasik.client.system.aura.AuraUtils5;
import dev.dimasik.client.system.combat.AimAssistEvent3;
import dev.dimasik.client.system.combat.AimAssistEvent;
import dev.dimasik.client.system.combat.AimbotComponent5;
import dev.dimasik.client.system.visual.AmbienceUtils;
import dev.dimasik.client.system.rotation.RotationRegistry;
import dev.dimasik.client.system.aura.AuraEvent3;
import dev.dimasik.client.system.event.AhEvent3;
import dev.dimasik.client.system.feature.AiTesterUtils;
import dev.dimasik.client.system.event.AhEvent2;
import dev.dimasik.client.system.aura.AuraUtils2;
import dev.dimasik.client.system.rotation.RotationStrategy;
import dev.dimasik.client.system.aura.AuraUtils4;
import dev.dimasik.client.system.aura.AuraEvent2;
import dev.dimasik.client.system.event.AiAimbotEvent;
import dev.dimasik.client.system.rotation.RotationSensitivity;
import dev.dimasik.client.system.rotation.Spooky2CritSystem;
import dev.dimasik.client.system.ui.ThemeColorRole;
import java.util.HashSet;
import java.util.List;
import lombok.Generated;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;

public class Aura extends Module {
   public final SliderSetting f_719;
   private final SliderSetting backtrackReach;
   public final SliderSetting f_720;
   private final MultiChoiceSetting rotationModes;
   private final AimAssist ftAim = new AimAssist(true);
   private boolean ftFrameActive;
   private final AhEvent2<dev.dimasik.client.system.event.AutoShiftEvent> ftAttackListener = this::onFtAttack;
   private final CheckboxSetting funtimeFovRender;
   private final SliderSetting funtimeFov;
   private final CheckboxSetting ftTestFovRender;
   private final SliderSetting ftTestFov;
   private final SliderSetting zenithHold;
   private final AhEvent2<AimAssistEvent> funtimeFovListener = this::renderFuntimeFov;
   private final CheckboxSetting spTest;
   private final MultiChoiceSetting sprintMode;
   private final LegitSprintReset legitSprintReset = new LegitSprintReset();
   private final ShieldBreakController shieldBreaker = new ShieldBreakController();
   private final CheckboxSetting rotationWallCheck = new CheckboxSetting("Ротация: проверка стен", false);
   private final CheckboxSetting maxDamage = new CheckboxSetting("MaxDamage", false);
   private final CheckboxSetting akbRw = new CheckboxSetting("AKB (RW, эксперимент)", false);
   private final ReverseKnockbackExperiment akbExperiment = new ReverseKnockbackExperiment();
   private final MaxDamageSelection maxDamageSelection = new MaxDamageSelection();
   private final MaxDamageManager maxDamageManager = new MaxDamageManager(this.maxDamage::m_8768, this.maxDamageSelection);
   private final BooleanSetting maxDamageAdd = new BooleanSetting("MaxDamage: добавить из руки")
      .m_1472().m_1474(() -> this.addMaxDamageFromHand(false));
   private long lastAuraAttackNanos = System.nanoTime();
   private int auraHitCounter;
   private int mainBlAttackTicks;
   private boolean sendingMaceAttack;
   private final SliderSetting f_722;//>> src by @setsprinting @pointdlc
   private final SliderSetting f_723;//>> src by @setsprinting @pointdlc
   private final MultiChoiceSetting f_724;//>> src by @setsprinting @pointdlc
   private final SliderSetting f_725;//>> src by @setsprinting @pointdlc
   private final SliderSetting f_726;
   private final SliderSetting f_727;//>> src by @setsprinting @pointdlc
   private final SliderSetting f_728;
   private final SliderSetting f_729;//>> src by @setsprinting @pointdlc
   private final SliderSetting f_730;
   private final SliderSetting f_731;//>> src by @setsprinting @pointdlc
   private final SliderSetting f_732;
   private final SliderSetting f_733;//>> src by @setsprinting @pointdlc
   private final MultiChoiceSetting f_734;//>> src by @setsprinting @pointdlc
   private final MultiChoiceSetting f_735;
   private final SliderSetting f_736;
   private final SliderSetting f_737;
   public ItemListSetting f_738;
   private final MultiChoiceSetting f_739;
   private final ItemListSetting f_740;
   private final CheckboxSetting f_741;
   private final SliderSetting f_764;
   private final Aura.TemporaryRotation temporaryRotation;
   private RotationStrategy selectedRotation;
   private LivingEntity targetEntity;
   private boolean f_767;
   private final AhEvent2<AuraEvent2> f_768;
   private final AhEvent2<AhEvent3.Class_07sbU45IoaK910B1> f_769;
   private final AhEvent2<AhEvent3> f_770;
   private final AhEvent2<AimAssistEvent3> f_771;
   private final AhEvent2<AuraEvent> f_772;
   private final AhEvent2<AiAimbotEvent> f_773;
   private final AhEvent2<AhEvent> f_774;
   private int f_775;
   private long f_776;
   private long f_777;
   private int f_778;
   private long f_779;
   private float f_780;
   private float f_781;
   private float f_782;
   private float f_783;
   private long f_784;
   private float f_785;
   private float f_786;
   private float f_787;
   private float f_788;
   private boolean f_789;
   private long f_790;
   private boolean f_791;
   private boolean f_792;
   private final AhEvent2<AuraEvent3> f_793;
   private final AhEvent2<AimbotEvent.Class_13dQBetjQQOBNsco> funtimeMovementListener = this::onFuntimeMovementSent;
   private final ZenithAttackDelay zenithAttackDelay = new ZenithAttackDelay();
   private long holyWorldGroundAttackNanos;
   private final AhEvent2<AntiServerSwapEvent> zenithCorrectionListener = this::onZenithServerCorrection;
   private Vector2f funtimeSentRotation;
   private LivingEntity neuroViewTarget;
   private AABB neuroViewBox;
   private Vec3 funtimeSentEyePosition;
   private int funtimeSentTick = Integer.MIN_VALUE;
   private final AhEvent2<PvEvent> acceptedMovementListener = this::observeAcceptedMovement;
   private Object itemUsePlayer;
   private int itemUseTick = Integer.MIN_VALUE;
   private final AhEvent2<AimbotEvent2> movementAttemptListener = new AhEvent2<>() {
      @Override
      public void m_1781(AimbotEvent2 event) {
         if (event.m_1581() && event.m_7532() instanceof ServerboundMovePlayerPacket movement
               && movement.hasRotation() && f_11537.player != null && f_11537.level != null
               && f_11537.getConnection() != null && f_11537.isSameThread()) {
            Aura.this.ensureObservedMovementContext();
            Aura.this.rejectedMovementRotation = true;
         }
      }

      @Override
      public int m_1780() { return Integer.MIN_VALUE; }
   };
   private boolean rejectedMovementRotation;
   private Object observedMovementPlayer;
   private Object observedMovementConnection;
   private Object observedMovementLevel;
   private Vec3 observedMovementPosition;
   private Vector2f observedMovementRotation;
   private static final String f_794 = "Aura";
   private static final String f_795 = "Автоматически наводится и бьет таргетов";
   private static final String f_796 = "Дистанция атаки";
   private static final float f_797 = 3.0F;
   private static final float f_798 = 6.0F;
   private static final float f_799 = 0.1F;
   private static final String f_800 = "Дистанция ротации";
   private static final float f_801 = 1.5F;
   private static final float f_802 = 5.0F;
   private static final float f_803 = 0.1F;
   private static final String f_804 = "Тип ротации";
   private static final String ROTATION_SMOOTH = "Smooth";
   private static final String ROTATION_SNAP = "Snap";
   private static final String ROTATION_SLOTH = "Sloth";
   private static final String ROTATION_FUNTIME_SNAP = "FuntimeSnap";
   private static final String ROTATION_HOLY_WORLD = "HolyWorld";
   private static final String ZENITH_FUNTIME = "FuntimeTest";
   private static final String ZENITH_EXPLOIT = "FuntimeTest2";
   private static final String ROTATION_FT_TEST = "FTTest";
   private static final String ROTATION_FT_NEW = "FTNew";
   private static final String ROTATION_BMW = "BMW";
   private static final String ROTATION_LEGIT = "Legit";
   private static final String ROTATION_FT_LEGIT = "FTlegit";
   private static final String ROTATION_HVH = "HvH";
   private static final String ROTATION_REALLY_WORLD = "РВ";
   private static final String ROTATION_SPOOKY = "Spooky";
   private static final String ROTATION_SPOOKY_DUEL = "Spooky Duel";
   private static final String ROTATION_SPOOKY_ANKA = "Spooky Anka";
   private static final String ROTATION_SPOOKY_TEST = "СпукиТест";
   private static final String ROTATION_SP2 = "SP2";
   private static final String ROTATION_NEURO = "Neuro";
   private static final String ROTATION_NEURO_V2 = "Neurov2";
   private static final String ROTATION_MAIN_BL_TEST = "MainBLTEST";
   private static final String f_813 = "Фактор высоты";
   private static final float f_814 = 0.5F;
   private static final float f_815 = 0.05F;
   private static final String f_816 = "Скорость Генерации";
   private static final float f_817 = 1.5F;
   private static final float f_818 = 6.0F;
   private static final float f_819 = 0.1F;
   private static final String f_820 = "Вид ротации";
   private static final String f_821 = "Обычная";
   private static final String f_822 = "Дефенсив";
   private static final String f_823 = "Джиттер";
   private static final String f_824 = "Предсказание";
   private static final float f_825 = 0.15F;
   private static final float f_826 = 0.01F;
   private static final String f_827 = "Скорость аима";
   private static final float f_828 = 3.5F;
   private static final float f_829 = 0.5F;
   private static final float f_830 = 20.0F;
   private static final float f_831 = 0.1F;
   private static final String f_832 = "FOV аима";
   private static final float f_833 = 40.0F;
   private static final float f_834 = 5.0F;
   private static final float f_835 = 120.0F;
   private static final String f_836 = "Множитель скорости";
   private static final float f_837 = 4.3F;
   private static final float f_838 = 5.0F;
   private static final float f_839 = 60.0F;
   private static final float f_840 = 0.1F;
   private static final String f_841 = "Доля вертикали";
   private static final float f_842 = 0.1F;
   private static final float f_843 = 0.1F;
   private static final float f_844 = 1.5F;
   private static final float f_845 = 0.05F;
   private static final String f_846 = "Резкость доводки";
   private static final float f_847 = 12.0F;
   private static final float f_848 = 15.0F;
   private static final float f_849 = 0.5F;
   private static final String f_850 = "Плавность";
   private static final float f_851 = 0.45F;
   private static final float f_852 = 0.05F;
   private static final float f_853 = 0.5F;
   private static final float f_854 = 0.01F;
   private static final String f_855 = "Дрожание гориз.";
   private static final float f_856 = 3.0F;
   private static final float f_857 = 0.1F;
   private static final String f_858 = "Дрожание верт.";
   private static final float f_859 = 3.0F;
   private static final float f_860 = 3.0F;
   private static final float f_861 = 0.1F;
   private static final String f_862 = "Точка прицела";
   private static final String f_863 = "Проекция";
   private static final String f_864 = "Центр тела";
   private static final String f_865 = "Голова";
   private static final String f_866 = "Ближайшая точка";
   private static final String f_867 = "Тип сортировки";
   private static final String f_868 = "Умная";
   private static final String f_869 = "Дистанция";
   private static final String f_870 = "Здоровье";
   private static final String f_871 = "Броня";
   private static final String f_872 = "Ускорение";
   private static final float f_873 = 6.0F;
   private static final float f_874 = 0.1F;
   private static final String f_875 = "Тики";
   private static final float f_876 = 8.0F;
   private static final String f_877 = "Настройки";
   private static final String f_878 = "Только криты";
   private static final String f_879 = "Только в прыжке";
   private static final String f_880 = "Проверять кулдаун";
   private static final String f_881 = "Проверять наводку";
   private static final String f_882 = "Ломать щит";
   private static final String f_883 = "Отжимать щит";
   private static final String f_884 = "Не бить когда ешь";
   private static final String f_885 = "Обход через стены";
   private static final String f_886 = "Тпс синх";
   private static final String f_887 = "Коррекция движения";
   private static final String f_888 = "Полноценная";
   private static final String f_889 = "Сфокусированная";
   private static final String f_890 = "Незаметная";
   private static final String TARGET_CORRECTION = "Таргет";
   private static final String TARGET_CORRECTION_V2 = "Таргетв2";
   private static final String f_891 = "Таргеты";
   private static final String f_892 = "Игроки";
   private static final String f_893 = "Голые";
   private static final String f_894 = "Друзья";
   private static final String f_895 = "Мобы";
   private static final String f_896 = "Включить ClientLook";
   private static final String f_897 = "Отображение цели";
   private static final String f_898 = "Квадрат";
   private static final String f_899 = "Кольцо";
   private static final String f_900 = "Кристалики";
   private static final String f_901 = "Куб";
   private static final String f_902 = "Молнии";
   private static final String f_903 = "Обруч";
   private static final String f_904 = "Пентограмма";
   private static final String f_905 = "Призраки";
   private static final String f_906 = "Ромбики";
   private static final String f_907 = "Треугольник";
   private static final String f_908 = "Сквозь стены";
   private static final String f_909 = "Размер частиц желе";
   private static final float f_910 = 0.2F;
   private static final float f_911 = 0.08F;
   private static final float f_912 = 0.45F;
   private static final float f_913 = 0.01F;
   private static final String f_914 = "Слои желе";
   private static final float f_915 = 14.0F;
   private static final float f_916 = 6.0F;
   private static final float f_917 = 22.0F;
   private static final String f_918 = "Тип кольца";
   private static final String f_919 = "Тип 1";
   private static final String f_920 = "Тип 2";
   private static final String f_921 = "Тип 3";
   private static final String f_922 = "Тип квадрата";
   private static final String f_923 = "Тип 1";
   private static final String f_924 = "Тип 2";
   private static final String f_925 = "Тип призраков";
   private static final String f_926 = "Тип 1";
   private static final String f_927 = "Тип 2";
   private static final String f_928 = "Тип 3";
   private static final String f_929 = "Тип 4";
   private static final String f_930 = "Тип 5";
   private static final String f_931 = "Тип 6";
   private static final String f_932 = "Тип 7";
   private static final String f_933 = "Тип 8";
   private static final String f_934 = "Тип кристалликов";
   private static final String f_935 = "Тип 1";
   private static final String f_936 = "Тип 2";
   private static final String f_937 = "Тип 3";
   private static final String f_938 = "Тип 4";
   private static final String f_939 = "Просвечивать кристаллы";
   private static final String f_940 = "Тип молний";
   private static final String f_941 = "Тип 1";
   private static final String f_942 = "Тип 2";
   private static final String f_943 = "Тип 3";
   private static final String f_944 = "Просвечивать";
   private static final String f_945 = "Освещение";
   private static final String f_946 = "Скорость кольца";
   private static final float f_947 = 1.2F;
   private static final float f_948 = 0.1F;
   private static final float f_949 = 5.0F;
   private static final float f_950 = 0.1F;
   private static final String f_951 = "Кол-во душ";
   private static final float f_952 = 3.0F;
   private static final float f_953 = 4.0F;
   private static final String f_954 = "Красный при ударе";
   private static final String f_955 = "Авто цвет под тему";
   private static final String f_956 = "Цвет отображения";
   private static final int f_957 = -65400;
   private static final String f_958 = "Цвет градиента кристаллов";
   private static final int f_959 = -11486721;
   private static final String f_960 = "Свечение";
   private static final String f_961 = "Просвечивать";
   private static final String f_962 = "Искажение";
   private static final String f_963 = "Сила искажения";
   private static final float f_964 = 12.0F;
   private static final float f_965 = 3.0F;
   private static final float f_966 = 30.0F;
   private static final String f_967 = "FuntimeSnap";
   private static final double f_968 = 0.5;
   private static final double f_969 = 1.0E-6;
   private static final float f_970 = -90.0F;
   private static final float f_971 = 90.0F;
   private static final float f_972 = 1.0E-9F;
   private static final float f_973 = 0.05F;
   private static final float f_974 = 7.5F;
   private static final float f_975 = -7.5F;
   private static final float f_976 = -90.0F;
   private static final float f_977 = 90.0F;
   private static final String f_978 = "Кольцо";
   private static final String f_979 = "Тип 3";
   private static final String f_980 = "Желе";
   private static final String f_981 = "Кольцо";
   private static final String f_982 = "Тип 3";
   private static final String f_983 = "FuntimeSnap";
   private static final float f_984 = 6.0F;
   private static final String f_985 = "FuntimeSnap";
   private static final String f_986 = "Legit";
   private static final String f_987 = "Spooky";
   private static final String f_988 = "BMW";
   private static final String f_989 = "Snap";
   private static final String f_990 = "Snap";
   private static final String f_991 = "Только криты";
   private static final String f_992 = "Только в прыжке";
   private static final String f_993 = "Проверять кулдаун";
   private static final float f_994 = 20.0F;
   private static final String f_995 = "Model loaded successfully!";
   private static final String f_996 = "FuntimeSnap";
   private static final String f_997 = "BMW";
   private static final String f_998 = "Snap";
   private static final String f_999 = "FuntimeSnap";
   private static final String f_1000 = "BMW";
   private static final String f_1001 = "Snap";
   private static final String f_1002 = "Legit";
   private static final String f_1003 = "Сфокусированная";
   private static final String f_1004 = "Незаметная";
   private static final String f_1005 = "Полноценная";
   private static final String f_1006 = "Spooky";
   private static final String LEGACY_FUNTIME_MODE = "Funtime";
   private static final String LEGACY_HUMAN_MODE = "Human";
   private static final String f_1019 = "Не бить когда ешь";
   private static final String f_1020 = "Только криты";
   private static final String f_1021 = "Только в прыжке";
   private static final String f_1022 = "Проверять кулдаун";
   private static final String f_1023 = "Отжимать щит";
   private static final String f_1024 = "HvH";
   private static final String f_1025 = "Smooth";
   private static final String f_1026 = "Ломать щит";
   private static final String f_1027 = "FuntimeSnap";
   private static final double f_1028 = 1.0E-4;
   private static final double f_1029 = 1.25;
   private static final String f_1030 = "HvH";
   private static final String f_1031 = "Smooth";
   private static final String f_1032 = "Только криты";
   private static final String f_1033 = "Только в прыжке";
   private static final String f_1034 = "Проверять кулдаун";
   private static final String f_1035 = "Только криты";
   private static final String f_1036 = "Только в прыжке";
   private static final String f_1037 = "Проверять кулдаун";
   private static final String f_1038 = "FuntimeSnap";
   private static final String f_1041 = "Проверять наводку";
   private static final String f_1042 = "Игроки";
   private static final String f_1043 = "Голые";
   private static final String f_1044 = "Друзья";
   private static final String f_1045 = "Мобы";
   private static final double f_1046 = Double.MAX_VALUE;
   private static final double f_1047 = 1.0E-6;
   private static final double f_1048 = 80.0;
   private static final double f_1049 = 0.01;
   private static final double f_1050 = 10000.0;
   private static final float f_1051 = 6.0F;
   private static final String f_1052 = "Игроки";
   private static final String f_1053 = "Голые";
   private static final String f_1054 = "Друзья";
   private static final String f_1055 = "Мобы";
   private static final String f_1056 = "Игроки";
   private static final String f_1057 = "Голые";
   private static final String f_1058 = "Друзья";
   private static final String f_1059 = "Мобы";
   private static final String f_1060 = "Не бить когда ешь";
   private static final String f_1061 = "Только криты";
   private static final String f_1062 = "Только в прыжке";
   private static final String f_1063 = "Проверять кулдаун";
   private static final float f_1064 = 0.5F;
   private static final float f_1065 = 0.5F;
   private static final double f_1066 = 90.0;
   private static final float f_1067 = 1.0E9F;
   private static final float f_1068 = 0.05F;
   private static final long f_1069 = 4166666L;
   private static final long f_1070 = 4166666L;
   private static final String f_1071 = "Legit";
   private static final String f_1072 = "Spooky";
   private static final float f_1073 = 1.0E9F;
   private static final float f_1074 = 0.05F;
   private static final double f_1075 = 90.0;
   private static final long f_1076 = 140000000L;
   private static final float f_1077 = -1.1F;
   private static final float f_1078 = 1.1F;
   private static final float f_1079 = -0.9F;
   private static final float f_1080 = 0.9F;
   private static final float f_1081 = -90.0F;
   private static final float f_1082 = 90.0F;
   private static final float f_1083 = 650.0F;
   private static final float f_1084 = 11.0F;
   private static final float f_1085 = -9.5F;
   private static final float f_1086 = 1.0E-5F;
   private static final float f_1087 = -90.0F;
   private static final float f_1088 = 90.0F;
   private static final double f_1089 = 0.6;
   private static final double f_1090 = 0.6;
   private static final String f_1091 = "Центр тела";
   private static final String f_1092 = "Голова";
   private static final double f_1093 = 0.5;
   private static final double f_1094 = 0.15;
   private static final double f_1095 = 0.5;
   private static final String f_1096 = "Ближайшая точка";
   private static final double f_1097 = 1.0E-4;
   private static final double f_1098 = 0.5;
   private static final double f_1099 = 90.0;
   private static final double f_1100 = Double.MAX_VALUE;
   private static final float f_1101 = -1.0F;
   private static final float f_1102 = -1.0F;
   private static final float f_1103 = 0.02F;
   private static final String f_1104 = "Обход через стены";
   private static final String f_1105 = "BMW";
   private static final String f_1106 = "HvH";
   private static final String f_1107 = "Smooth";
   private static final float f_1108 = 20.0F;
   private static final float f_1109 = 5.0F;
   private static final String f_1110 = "Призраки";
   private static final String f_1111 = "Тип 2";
   private static final String f_1112 = "Тип 4";
   private static final String f_1113 = "Тип 5";
   private static final String f_1114 = "Призраки";
   private static final String f_1115 = "Тип 2";
   private static final String f_1116 = "Тип 4";
   private static final String f_1117 = "Тип 5";
   private static final String f_1118 = "Призраки";
   private static final String f_1119 = "Тип 2";
   private static final String f_1120 = "Тип 4";
   private static final String f_1121 = "Тип 5";
   private static final String f_1122 = "Призраки";
   private static final String f_1123 = "Тип 2";
   private static final String f_1124 = "Ромбики";
   private static final String f_1125 = "Кольцо";
   private static final String f_1126 = "Тип 2";
   private static final String f_1127 = "Призраки";
   private static final String f_1128 = "Тип 2";
   private static final String f_1129 = "Тип 3";
   private static final String f_1130 = "Тип 4";
   private static final String f_1131 = "Тип 5";
   private static final String f_1132 = "Призраки";
   private static final String f_1133 = "Тип 6";
   private static final String f_1134 = "Кольцо";
   private static final String f_1135 = "Призраки";
   private static final String f_1136 = "Кристалики";
   private static final String f_1137 = "Молнии";
   private static final String f_1138 = "Молнии";
   private static final String f_1139 = "Молнии";
   private static final String f_1140 = "Кристалики";
   private static final String f_1141 = "Кристалики";
   private static final String f_1142 = "Призраки";
   private static final String f_1143 = "Квадрат";
   private static final String f_1144 = "Кольцо";
   private static final String f_1145 = "Только криты";
   private static final String f_1146 = "Snap";
   private static final String f_1147 = "Sloth";
   private static final String f_1148 = "Legit";
   private static final String f_1149 = "Legit";
   private static final String f_1150 = "Legit";
   private static final String f_1151 = "Legit";
   private static final String f_1152 = "Legit";
   private static final String f_1153 = "Legit";
   private static final String f_1154 = "Legit";
   private static final String f_1155 = "Legit";
   private static final String f_1156 = "Legit";
   private static final String f_1157 = "HvH";
   private static final String f_1158 = "Обычная";
   private static final String f_1159 = "HvH";
   private static final String f_1160 = "Neuro";
   private static final String f_1161 = "Neuro";

   public LivingEntity m_1008(float var1) {
      if (f_11537.player != null && f_11537.level != null && !(var1 <= 0.0F)) {
         List var2 = AuraUtils4.m_7570(
            var1, this.f_740.m_7145(f_1042), this.f_740.m_7145(f_1043), this.f_740.m_7145(f_1044), this.f_740.m_7145(f_1045)
         );
         Vec3 var3 = f_11537.player.position();
         Vec3 var4 = f_11537.player.getDeltaMovement();
         LivingEntity var5 = null;
         double var6 = f_1046;

         for (LivingEntity var9 : (Iterable<LivingEntity>) (Iterable) var2) {
            Vec3 var10 = var9.position().subtract(var3);
            Vec3 var11 = var9.getDeltaMovement().subtract(var4);
            double var12 = var11.lengthSqr();
            double var14 = var12 < f_1047 ? 0.0 : -var10.dot(var11) / var12;
            var14 = Mth.clamp(var14, 0.0, f_1048);
            Vec3 var16 = var10.add(var11.scale(var14));
            double var17 = var10.dot(var4);
            double var19 = var16.lengthSqr() + var14 * f_1049 + (var17 <= 0.0 ? f_1050 : 0.0);
            if (var19 < var6) {
               var6 = var19;
               var5 = var9;
            }
         }

         return var5;
      } else {
         return null;
      }
   }

   private void m_1009() {
      long var1 = System.nanoTime();
      if (this.f_777 == 0L) {
         this.f_777 = var1;
      }

      long var3 = var1 - this.f_777;
      this.f_778 = this.f_778 + (int)(var3 / f_1069);
      this.f_777 = this.f_777 + this.f_778 * f_1070;

      for (this.f_778 = Math.min(this.f_778, 240); this.f_778 > 0; this.f_778--) {
         if (this.rotationModes.m_7568(f_1071) && !this.f_767) {
            this.m_1113();
         }

      }
   }

   public double[] m_1011(double var1, double var3) {
      if (f_11537.player != null && this.targetEntity != null) {
         double var5 = this.targetEntity.getX() - f_11537.player.getX();
         double var7 = this.targetEntity.getZ() - f_11537.player.getZ();
         double var9 = Math.hypot(var5, var7);
         if (!(var9 < f_1028) && !(var9 > this.attackReach() + f_1029)) {
            double var11 = var5 / var9;
            double var13 = var7 / var9;
            double var15 = var1 * var11 + var3 * var13;
            if (var15 < 0.0) {
               var1 -= var11 * var15;
               var3 -= var13 * var15;
            }

            return new double[]{var1, var3};
         } else {
            return new double[]{var1, var3};
         }
      } else {
         return new double[]{var1, var3};
      }
   }

public boolean m_1013() {
      return this.m_776() && (this.rotationModes.m_7568(f_1030) || this.rotationModes.m_7568(f_1031)) && this.targetEntity != null;
   }

   private void m_1014() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      if (this.selectedRotation == var1.getLegitRotation() || var1.getActiveRotation() == var1.getLegitRotation()) {
         RotationManager var2 = DimasikClient.m_9057().m_9052().m_6342();
         var2.getCameraRotation().set(var2.getCalculatedRotation());
         if (f_11537.player != null) {
            f_11537.player.setYRot(var2.getCalculatedRotation().x);
            f_11537.player.setXRot(var2.getCalculatedRotation().y);
         }
      }
   }

   @Generated
   public MultiChoiceSetting m_1016() {
      return this.f_739;
   }

   @Generated
   public void m_1017(long var1) {
      this.f_779 = var1;
   }

   private void m_1018() {
      if (this.targetEntity != null && this.canRotateTo(this.targetEntity) && f_11537.gui.screen() == null) {
         long var1 = System.nanoTime();
         float var3 = this.f_779 == 0L ? 0.0F : (float)(var1 - this.f_779) / f_1073;
         this.f_779 = var1;
         var3 = Mth.clamp(var3, 0.0F, f_1074);
         if (!(var3 <= 0.0F)) {
            Vec3 var4 = this.m_1118(this.targetEntity);
            float var5 = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(var4.z, var4.x)) - f_1075);
            float var6 = (float)(-Math.toDegrees(Math.atan2(var4.y, Math.hypot(var4.x, var4.z))));
            long var7 = f_1076;
            if (var1 - this.f_784 >= var7) {
               this.f_785 = AuraUtils.m_1302(f_1077, f_1078);
               this.f_786 = AuraUtils.m_1302(f_1079, f_1080);
               this.f_784 = var1;
            }

            float var9 = f_11537.player.getYRot();
            float var10 = f_11537.player.getXRot();
            float var11;
            float var12;
            if (AuraUtils2.m_6784(var9, var10, this.attackReach(), this.targetEntity, false)) {
               var11 = 0.0F;
               var12 = 0.0F;
            } else {
               var11 = Mth.wrapDegrees(var5 + this.f_785 - var9);
               var12 = Mth.wrapDegrees(var6 + this.f_786 - var10);
               var12 = Mth.clamp(var10 + var12, f_1081, f_1082) - var10;
            }

            float var13 = f_1083;
            float var14 = f_1084;
            float var15 = Mth.clamp(Math.abs(var11) * var14, 0.0F, var13) * Math.signum(var11);
            float var16 = Mth.clamp(Math.abs(var12) * var14, 0.0F, var13) * Math.signum(var12);
            float var17 = 1.0F - (float)Math.exp(f_1085 * var3);
            this.f_780 = this.f_780 + (var15 - this.f_780) * var17;
            this.f_781 = this.f_781 + (var16 - this.f_781) * var17;
            float var18 = this.f_780 * var3;
            float var19 = this.f_781 * var3;
            if (Math.abs(var18) > Math.abs(var11)) {
               var18 = var11;
            }

            if (Math.abs(var19) > Math.abs(var12)) {
               var19 = var12;
            }

            float var20 = RotationSensitivity.currentMinimumStep();
            if (var20 > f_1086) {
               float var21 = var18 + this.f_782;
               float var22 = Math.round(var21 / var20) * var20;
               this.f_782 = var21 - var22;
               var18 = var22;
               float var23 = var19 + this.f_783;
               float var24 = Math.round(var23 / var20) * var20;
               this.f_783 = var23 - var24;
               var19 = var24;
            }

            float var27 = var9 + var18;
            float var28 = Mth.clamp(var10 + var19, f_1087, f_1088);
            this.temporaryRotation.setTargetPosition(this.targetEntity.position().add(0.0, this.targetEntity.getBbHeight() * f_1089, 0.0));
            this.temporaryRotation.m_1005(var27, var28);
            if (DimasikClient.m_9057().m_9049().m_2813().scheduleRotation(this.temporaryRotation, 1, 6)) {
               DimasikClient.m_9057().m_9052().m_6342().getCalculatedRotation().set(var27, var28);
               f_11537.player.setYRot(var27);
               f_11537.player.setXRot(var28);
            }
         }
      } else {
         this.f_779 = System.nanoTime();
         this.f_780 = 0.0F;
         this.f_781 = 0.0F;
         this.f_782 = 0.0F;
         this.f_783 = 0.0F;
      }
   }

   @Generated
   public SliderSetting m_1019() {
      return this.f_733;
   }

   @Generated
   public SliderSetting m_1021() {
      return this.f_720;
   }

   @Generated
   public float m_1022() {
      return this.f_781;
   }

   @Override
   public void m_732() {
      this.ftAim.m_732();
      this.zenithAttackDelay.reset();
      this.holyWorldGroundAttackNanos = 0L;
      this.ftFrameActive = false;
      this.resetObservedMovement();
      this.akbExperiment.reset();
      this.restoreSlowFallingAxe();
      this.f_767 = false;
      RotationRegistry rotations = DimasikClient.m_9057().m_9049().m_2813();
      RotationManager manager = DimasikClient.m_9057().m_9052().m_6342();
      // Spooky Anka: при выключении оставляем прицел на цели (порт onDisableLockView).
      rotations.getZenithRotation().resetContext();
      manager.releaseKeepingView(rotations.getSpookyAnkaRotation());
      manager.releaseKeepingView(rotations.getSpookyTestRotation());
      if (!manager.releaseKeepingView(rotations.getSpookyRotation())) {
         this.m_1014();
         this.m_1071();
      }
      this.targetEntity = null;
      this.selectedRotation = null;
      this.f_775 = 0;
      this.f_776 = 0L;
      this.f_777 = 0L;
      this.f_778 = 0;
      this.f_779 = 0L;
      this.f_780 = 0.0F;
      this.f_781 = 0.0F;
      this.f_782 = 0.0F;
      this.f_783 = 0.0F;
      this.f_784 = 0L;
      this.f_785 = 0.0F;
      this.f_786 = 0.0F;
      this.f_789 = false;
      this.f_790 = 0L;
      this.resetSprintRelease();
      DimasikClient.m_9057().m_9049().m_2813().getSpookyRotation().m_1801();
      rotations.getSpookyDuelRotation().m_1801();
      rotations.getSpookyAnkaRotation().m_1801();
      rotations.getSpookyTestRotation().m_1801();
      rotations.getSp2Rotation().m_1801();
      rotations.getToshibaNeuroRotation().m_1801();
      Spooky2CritSystem.reset();
      this.shieldBreaker.reset();
      this.lastAuraAttackNanos = System.nanoTime();
      this.auraHitCounter = 0;
      this.mainBlAttackTicks = 0;
      DimasikClient.m_9057().m_9049().m_2813().getHvhRotation().m_1801();
      if (this.rotationModes.m_7568(f_1105)) {
         DimasikClient.m_9057().m_9049().m_2813().selectRotation(null);
      }
   }

   @Override
   public void m_778() {
      java.util.Arrays.fill(neuroChecks, 0L);
      neuroMissBoth = neuroLostIntersection = neuroUnpairedMiss = 0;
      neuroNoTargetTicks = 0;
      this.ftAim.m_778();
      this.zenithAttackDelay.reset();
      this.holyWorldGroundAttackNanos = 0L;
      this.resetObservedMovement();
      if (this.rotationModes.m_7568(ROTATION_NEURO) && !NeuroTraining.get().hasModel()) {
         AiTesterUtils.m_6731("Neuro: модели нет — наведение и атаки приостановлены. .neuro start default → .neuro save <имя>");
      }
      if (this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)) {
         DimasikClient.m_9057().m_9049().m_2813().getSpookyAnkaRotation().m_1801();
         Spooky2CritSystem.reset();
      }
      if (this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)) {
         DimasikClient.m_9057().m_9049().m_2813().getSpookyTestRotation().m_1801();
      }
   }

   @Generated
   public SliderSetting m_1023() {
      return this.f_731;
   }

   @Generated
   public AhEvent2<AhEvent3.Class_07sbU45IoaK910B1> m_1024() {
      return this.f_769;
   }

   private boolean m_1025(float var1) {
      RotationRegistry var2 = DimasikClient.m_9057().m_9049().m_2813();
      FuntimeSnapRotation var3 = var2.getFuntimeSnapRotation();
      if (!this.m_1075()) {
         if (var3.shouldKeepRotation()) {
            return true;
         }

         var2.clearRotation(var3);
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(var3);
         this.f_792 = true;
         return false;
      } else {
         if (this.f_792) {
            var3.clearReturn();
            this.f_792 = false;
         }

         if (this.targetEntity != null
            && !DimasikClient.m_9057().m_9049().m_2801().m_3544().m_5580()
            && (!f_11537.player.isUsingItem() || f_11537.player.isBlocking() || !this.f_738.m_7145(f_1060))) {
            ElytraTarget var4 = DimasikClient.m_9057().m_9049().m_2801().m_3574();
            float var5 = f_11537.player.isFallFlying()
                  && var4.m_776()
                  && this.targetEntity.isFallFlying()
                  && AuraUtils.m_1306(this.targetEntity) > var4.m_5076().m_8768().floatValue()
                  && var4.m_5086().m_8768()
               ? var4.m_5090().m_8768()
               : var1;
            int var6 = AuraUtils3.m_3381(this.targetEntity, this.f_738.m_7145(f_1061), this.f_738.m_7145(f_1062), true, var5, this.f_738.m_7145(f_1063), 5);
            if (this.shouldTrackMaceTarget()) var6 = 0;
            var3.updateTarget(this.targetEntity, var6);
            return true;
         } else {
            var3.updateTarget(this.targetEntity, -1);
            return true;
         }
      }
   }

   @Generated
   public void m_1026(boolean var1) {
      this.f_792 = var1;
   }

   private boolean m_1027() {
      ModuleManager var1 = DimasikClient.m_9057().m_9049().m_2801();
      return this.targetEntity != null && this.f_738.m_7145(f_1104) && !f_11537.player.hasLineOfSight(this.targetEntity) && !var1.m_3590().m_776() && !var1.m_3460().m_776();
   }

   @Generated
   public void m_1028(boolean var1) {
      this.f_789 = var1;
   }

   @Generated
   public SliderSetting m_1029() {
      return this.f_722;
   }

   @Generated
   public SliderSetting m_1031() {
      return this.f_725;
   }

   @Generated
   public MultiChoiceSetting m_1032() {
      return this.f_735;
   }

   @Generated
   public boolean m_1033() {
      return this.f_767;
   }

   @Generated
   public void m_1035(float var1) {
      this.f_787 = var1;
   }

@Generated
   public SliderSetting m_1037() {
      return this.f_726;
   }

   @Generated
   public float m_1038() {
      return this.f_785;
   }

@Generated
   public void m_1040(LivingEntity var1) {
      this.targetEntity = var1;
   }

   @Generated
   public AhEvent2<AimAssistEvent3> m_1041() {
      return this.f_771;
   }

public void m_1043(boolean var1) {
      this.f_767 = var1;
      if (var1) {
         this.m_1071();
      }
   }

   @Generated
   public void m_1044(long var1) {
      this.f_790 = var1;
   }

   private void m_1045(AuraEvent2 var1) {
      float var2 = var1.m_7588();
      float var3 = var1.m_7603();
      if (var2 != 0.0F || var3 != 0.0F) {
         double var4 = this.targetEntity.getX() - f_11537.player.getX();
         double var6 = this.targetEntity.getZ() - f_11537.player.getZ();
         float var8 = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(var6, var4)) - f_1099);
         double var9 = Mth.wrapDegrees(Math.toDegrees(AuraUtils5.m_4262(var8, var2, var3)));
         float var11 = var2;
         float var12 = var3;
         double var13 = f_1100;

         for (float var15 = f_1101; var15 <= 1.0F; var15++) {
            for (float var16 = f_1102; var16 <= 1.0F; var16++) {
               if (var15 != 0.0F || var16 != 0.0F) {
                  double var17 = Mth.wrapDegrees(Math.toDegrees(AuraUtils5.m_4262(f_11537.player.getYRot(), var15, var16)));
                  double var19 = Math.abs(Mth.wrapDegrees(var9 - var17));
                  if (var19 < var13) {
                     var13 = var19;
                     var11 = var15;
                     var12 = var16;
                  }
               }
            }
         }

         var1.m_7590(var11);
         var1.m_7596(var12);
      }
   }

@Generated
   public void m_1049(float var1) {
      this.f_781 = var1;
   }

   @Generated
   public SliderSetting m_1050() {
      return this.f_728;
   }

   @Generated
   public void m_1051(int var1) {
      this.f_778 = var1;
   }

   private void m_1053() {
      if (this.selectedRotation != null && this.targetEntity != null && this.canRotateTo(this.targetEntity) && !this.f_767) {
         ElytraTarget var1 = DimasikClient.m_9057().m_9049().m_2801().m_3574();
         this.selectedRotation
            .setTargetPosition(
               var1.m_5099(this.targetEntity, this.targetEntity.position().add(0.0, this.targetEntity.getBbHeight() * 0.5F + (f_11537.player.isFallFlying() ? f_1065 : 0.0F), 0.0))
            );
         DimasikClient.m_9057().m_9049().m_2813().selectRotation(this.selectedRotation);
      }
   }

@Generated
   public float m_1055() {
      return this.f_787;
   }

   @Generated
   public AhEvent2<AhEvent3> m_1056() {
      return this.f_770;
   }

   public boolean isFtLegitEnabled() {
      return this.m_776() && this.rotationModes.m_7568(ROTATION_FT_LEGIT);
   }

   private void onFtAttack(dev.dimasik.client.system.event.AutoShiftEvent event) {
      if (this.isFtLegitEnabled()
            && event.m_9372() == dev.dimasik.client.system.event.AutoShiftEvent.Class_327mRdjAqNoPaemJ.POST
            && event.m_9371() == f_11537.player && f_11537.player != null) {
         this.ftAim.onAttack(event.m_9370());
      }
   }

   public void updateFtLegitFrame() {
      if (this.isFtLegitEnabled()) {
         if (!this.ftFrameActive) {
            this.ftAim.m_778();
            this.ftFrameActive = true;
         }
         this.ftAim.updateFrame(true);
      } else if (this.ftFrameActive) {
         this.ftAim.m_732();
         this.ftFrameActive = false;
      }
   }

   private void m_1057() {
      this.releaseSpookyTestViewOnTargetDeath();
      if (this.rotationModes.m_7568(ROTATION_FT_LEGIT)) {
         this.targetEntity = this.ftAim.ftAuraTarget();
         if (this.targetEntity != null && !this.canRotateTo(this.targetEntity)) this.targetEntity = null;
         return;
      }
      this.targetEntity = this.selectAuraTarget(this.targetEntity);
   }

   private void releaseSpookyTestViewOnTargetDeath() {
      if (!this.rotationModes.m_7568(ROTATION_SPOOKY_TEST) || this.targetEntity == null || this.targetEntity.isAlive()) {
         return;
      }

      this.targetEntity = null;
      DimasikClient client = DimasikClient.m_9057();
      client.m_9052().m_6342().releaseKeepingView(client.m_9049().m_2813().getSpookyTestRotation());
   }

   public LivingEntity selectFtLegitTarget(LivingEntity previousTarget) {
      if (!this.isFtLegitEnabled() || f_11537.player == null || f_11537.level == null) return null;
      return this.selectAuraTarget(previousTarget);
   }

   private LivingEntity selectAuraTarget(LivingEntity previousTarget) {
      ElytraTarget var1 = DimasikClient.m_9057().m_9049().m_2801().m_3574();
      float var2 = this.attackReach();
      if (var1.m_776()) {
         var2 = var1.m_5090().m_8768();
      }

      if (DimasikClient.m_9057().m_9049().m_2801().m_3590().m_776() || DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776()) {
         var2 = f_1051;
      }

      if (f_11537.player.isFallFlying() && var1.m_776()) {
         return AuraUtils4.m_7574(
            previousTarget,
            this.maceHelperSearchRange(var2 + var1.m_5087().m_8768()),
            this.f_740.m_7145(f_1052),
            this.f_740.m_7145(f_1053),
            this.f_740.m_7145(f_1054),
            this.f_740.m_7145(f_1055),
            this.f_735,
            this::isTargetEligibleForRotation
         );
      } else {
         return AuraUtils4.m_7574(
            previousTarget,
            this.maceHelperSearchRange(var2 + this.f_720.m_8768()),
            this.f_740.m_7145(f_1056),
            this.f_740.m_7145(f_1057),
            this.f_740.m_7145(f_1058),
            this.f_740.m_7145(f_1059),
            this.f_735,
            this::isTargetEligibleForRotation
         );
      }
   }

   private boolean isTargetEligibleForRotation(LivingEntity target) {
      return this.canRotateTo(target) && this.isFuntimeTargetEligible(target)
         && (!this.rotationModes.m_7568(ROTATION_FT_LEGIT) || this.ftAim.isFtAuraTargetEligible(target));
   }

   private boolean canRotateTo(LivingEntity target) {
      return !this.rotationWallCheck.m_8768() || f_11537.player != null && target != null && f_11537.player.hasLineOfSight(target);
   }

   public void m_1058(float var1) {
      if (!this.m_1128()) {
         this.f_789 = false;
         this.f_790 = 0L;
      } else {
         Vec3 var2 = f_11537.player.getEyePosition(var1);
         Vec3 var3 = this.targetEntity.getPosition(var1).add(0.0, this.targetEntity.getBbHeight() * f_968, 0.0);
         Vec3 var4 = var3.subtract(var2);
         double var5 = Math.sqrt(var4.x * var4.x + var4.z * var4.z);
         float var7 = (float)Math.toDegrees(Math.atan2(-var4.x, var4.z));
         float var8 = (float)Math.toDegrees(-Math.atan2(var4.y, Math.max(var5, f_969)));
         var8 = Mth.clamp(var8, f_970, f_971);
         long var9 = System.nanoTime();
         RotationManager var11 = DimasikClient.m_9057().m_9052().m_6342();
         if (!this.f_789) {
            Vector2f var12 = var11.getCameraRotation();
            if (var11.getActiveStrategy() != null) {
               this.f_787 = var12.x;
               this.f_788 = var12.y;
            } else {
               this.f_787 = f_11537.player.getYRot();
               this.f_788 = f_11537.player.getXRot();
            }

            this.f_789 = true;
            this.f_790 = var9;
         }

         float var16 = (float)(var9 - this.f_790) * f_972;
         this.f_790 = var9;
         var16 = Mth.clamp(var16, 0.0F, f_973);
         float var13 = f_974;
         float var14 = 1.0F - (float)Math.exp(f_975 * var16);
         this.f_787 = this.f_787 + Mth.wrapDegrees(var7 - this.f_787) * var14;
         this.f_788 = this.f_788 + (var8 - this.f_788) * var14;
         this.f_788 = Mth.clamp(this.f_788, f_976, f_977);
         var11.getCameraRotation().set(this.f_787, this.f_788);
      }
   }

   @Generated
   public void m_1059(float var1) {
      this.f_782 = var1;
   }

public Aura() {
      super(f_794, f_795, Category.COMBAT);
      this.f_719 = new SliderSetting(f_796, f_797, 0.1F, f_798).m_828(f_799);
      this.backtrackReach = new SliderSetting("Дистанция Backtrack", 4.0F, 0.1F, 6.0F).m_828(0.1F);
      this.f_720 = new SliderSetting(f_800, f_801, 0.0F, f_802).m_828(f_803);
      this.rotationModes = new MultiChoiceSetting(
         f_804,
         new ModuleEntry(ROTATION_SMOOTH),
         new ModuleEntry(ROTATION_SNAP),
         new ModuleEntry(ROTATION_SLOTH),
         new ModuleEntry(ROTATION_FT_NEW),
         new ModuleEntry(ROTATION_FUNTIME_SNAP).m_1185(() -> false),
         new ModuleEntry(ROTATION_BMW),
         new ModuleEntry(ROTATION_LEGIT),
         new ModuleEntry(ROTATION_FT_LEGIT),
         new ModuleEntry(ROTATION_HVH),
         new ModuleEntry(ROTATION_REALLY_WORLD),
         new ModuleEntry(ROTATION_SPOOKY),
         new ModuleEntry(ROTATION_SPOOKY_DUEL),
         new ModuleEntry(ROTATION_SPOOKY_ANKA),
         new ModuleEntry(ROTATION_SPOOKY_TEST),
         new ModuleEntry(ROTATION_SP2),
         new ModuleEntry(ROTATION_NEURO),
         new ModuleEntry(ROTATION_NEURO_V2),
         new ModuleEntry(ROTATION_MAIN_BL_TEST),
         new ModuleEntry(ROTATION_HOLY_WORLD),
         new ModuleEntry(ZENITH_FUNTIME).m_1185(() -> false),
         new ModuleEntry(ZENITH_EXPLOIT).m_1185(() -> false),
         new ModuleEntry(ROTATION_FT_TEST).m_1185(() -> false)
      );
      for (var setting : this.ftAim.ftAuraSettings()) {
         setting.m_8763(() -> this.rotationModes.m_7568(ROTATION_FT_LEGIT));
         this.m_795(setting);
      }
      this.funtimeFov = new SliderSetting("FuntimeSnap: FOV", 60.0F, 10.0F, 160.0F).m_828(1.0F)
            .m_822(() -> this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP));
      this.funtimeFovRender = new CheckboxSetting("FuntimeSnap: показывать FOV", true)
            .m_822(() -> this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP));
      this.zenithHold = new SliderSetting("FuntimeTest: удержание (%)", 50f, 0f, 100f).m_828(5f)
            .m_822(() -> this.rotationModes.m_7568(ZENITH_FUNTIME));
      this.ftTestFov = new SliderSetting("FTTest: FOV", 360.0F, 20.0F, 360.0F).m_828(1.0F)
            .m_822(() -> this.rotationModes.m_7568(ROTATION_FT_TEST));
      this.ftTestFovRender = new CheckboxSetting("FTTest: показывать FOV", true)
            .m_822(() -> this.rotationModes.m_7568(ROTATION_FT_TEST));
      this.spTest = new CheckboxSetting("Sp test", false)
            .m_822(() -> this.rotationModes.m_7568(ROTATION_SPOOKY));
      this.sprintMode = new MultiChoiceSetting("Спринт", 1, new ModuleEntry("HVH"), new ModuleEntry("Normal"),
            new ModuleEntry("Legit"), new ModuleEntry("SuperLegit"), new ModuleEntry("None"));
      this.f_722 = new SliderSetting(f_813, f_814, 0.0F, 1.0F).m_828(f_815).m_822(() -> this.rotationModes.m_7568(f_1161));
      this.f_723 = new SliderSetting(f_816, f_817, 1.0F, f_818)
         .m_828(f_819)
         .m_822(() -> this.rotationModes.m_7568(f_1160) && FabricLoader.getInstance().isDevelopmentEnvironment());
      this.f_724 = new MultiChoiceSetting(f_820, new ModuleEntry(f_821), new ModuleEntry(f_822), new ModuleEntry(f_823))
         .m_822(() -> this.rotationModes.m_7568(f_1159));
      this.f_725 = new SliderSetting(f_824, f_825, 0.0F, 1.0F).m_828(f_826).m_822(() -> this.rotationModes.m_7568(f_1157) && this.f_724.m_7568(f_1158));
      this.f_726 = new SliderSetting(f_827, f_828, f_829, f_830).m_828(f_831).m_822(() -> this.rotationModes.m_7568(f_1156));
      this.f_727 = new SliderSetting(f_832, f_833, f_834, f_835).m_828(1.0F).m_822(() -> this.rotationModes.m_7568(f_1155));
      this.f_728 = new SliderSetting(f_836, f_837, f_838, f_839).m_828(f_840).m_822(() -> this.rotationModes.m_7568(f_1154));
      this.f_729 = new SliderSetting(f_841, f_842, f_843, f_844).m_828(f_845).m_822(() -> this.rotationModes.m_7568(f_1153));
      this.f_730 = new SliderSetting(f_846, f_847, 1.0F, f_848).m_828(f_849).m_822(() -> this.rotationModes.m_7568(f_1152));
      this.f_731 = new SliderSetting(f_850, f_851, f_852, f_853).m_828(f_854).m_822(() -> this.rotationModes.m_7568(f_1151));
      this.f_732 = new SliderSetting(f_855, 1.0F, 0.0F, f_856).m_828(f_857).m_822(() -> this.rotationModes.m_7568(f_1150));
      this.f_733 = new SliderSetting(f_858, f_859, 0.0F, f_860).m_828(f_861).m_822(() -> this.rotationModes.m_7568(f_1149));
      this.f_764 = new SliderSetting("Шанс критов % (Spooky Anka)", 0.0F, 0.0F, 50.0F)
         .m_828(1.0F)
         .m_822(() -> this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA));
      this.f_734 = new MultiChoiceSetting(
            f_862,
            2,
            new ModuleEntry(f_863),
            new ModuleEntry(f_864),
            new ModuleEntry(f_865),
            new ModuleEntry(f_866)
         )
         .m_822(() -> this.rotationModes.m_7568(f_1148));
      this.f_735 = new MultiChoiceSetting(
         f_867, new ModuleEntry(f_868), new ModuleEntry(f_869), new ModuleEntry(f_870), new ModuleEntry(f_871)
      );
      this.f_736 = new SliderSetting(f_872, 1.0F, 1.0F, f_873).m_828(f_874).m_822(() -> this.rotationModes.m_7568(f_1147));
      this.f_737 = new SliderSetting(f_875, 2.0F, 1.0F, f_876).m_828(1.0F).m_822(() -> this.rotationModes.m_7568(f_1146));
      this.f_738 = new ItemListSetting(
         f_877,
         new ModuleEntry(f_878, true),
         new ModuleEntry(f_879, true).m_1185(() -> this.f_738.m_7145(f_1145)),
         new ModuleEntry(f_880, true),
         new ModuleEntry(f_881, false),
         new ModuleEntry(f_882, true),
         new ModuleEntry(f_883, true),
         new ModuleEntry(f_884, false),
         new ModuleEntry(f_885, false),
         new ModuleEntry(f_886, false)
      );
      this.f_739 = new MultiChoiceSetting(f_887, new ModuleEntry(f_888), new ModuleEntry(f_889), new ModuleEntry(f_890),
         new ModuleEntry(TARGET_CORRECTION), new ModuleEntry(TARGET_CORRECTION_V2));
      this.f_740 = new ItemListSetting(
         f_891,
         new ModuleEntry(f_892, true),
         new ModuleEntry(f_893, true),
         new ModuleEntry(f_894, false),
         new ModuleEntry(f_895, true)
      );
      this.f_741 = new CheckboxSetting(f_896, false);
      this.temporaryRotation = new Aura.TemporaryRotation();
      this.f_768 = this::m_1143;
      this.f_769 = this::m_1106;
      this.f_770 = new AhEvent2<>() {
         public void m_1781(AhEvent3 event) { m_1154(event); }
         public int m_1780() { return Integer.MIN_VALUE + 1; }
      };
      this.f_771 = this::m_1122;
      this.f_772 = this::m_1174;
      this.f_773 = this::m_1094;
      this.f_774 = this::m_1091;
      this.f_791 = false;
      this.f_793 = this::m_1175;
      this.f_720.m_814(() -> !this.rotationModes.m_7568(f_1106) && !this.rotationModes.m_7568(f_1107) ? f_1109 : f_1108);
      this.m_795(
         this.rotationModes,
         this.rotationWallCheck,
         this.funtimeFov,
         this.funtimeFovRender,
         this.ftTestFov,
         this.ftTestFovRender,
         this.zenithHold,
         this.akbRw.m_822(() -> this.rotationModes.m_7568(ROTATION_REALLY_WORLD)),
         new BooleanSetting("Neuro: запись семплов").m_1472().m_1474(() -> NeuroTraining.get().start(null))
             .m_822(() -> this.rotationModes.m_7568(ROTATION_NEURO)),
         new BooleanSetting("Neuro: остановить запись").m_1472().m_1474(() -> NeuroTraining.get().stop())
             .m_822(() -> this.rotationModes.m_7568(ROTATION_NEURO)),
         new BooleanSetting("Neuro: обучить и сохранить").m_1472().m_1474(() -> NeuroTraining.get().train())
             .m_822(() -> this.rotationModes.m_7568(ROTATION_NEURO)),
         new BooleanSetting("Neuro: сохранить модель").m_1472().m_1474(() -> NeuroTraining.get().save(null))
             .m_822(() -> this.rotationModes.m_7568(ROTATION_NEURO)),
         new BooleanSetting("Neuro: загрузить модель").m_1472().m_1474(() -> NeuroTraining.get().load(null))
             .m_822(() -> this.rotationModes.m_7568(ROTATION_NEURO)),
         new BooleanSetting("Neuro: статус").m_1472().m_1474(() -> NeuroTraining.get().status())
             .m_822(() -> this.rotationModes.m_7568(ROTATION_NEURO)),
         this.spTest,
         this.sprintMode,
         this.maxDamage,
         this.maxDamageAdd,
         this.f_724,
         this.f_723,
         this.f_722,
         this.f_725,
         this.f_726,
         this.f_727,
         this.f_728,
         this.f_729,
         this.f_730,
         this.f_731,
         this.f_732,
         this.f_733,
         this.f_734,
         this.f_735,
         this.f_738,
         this.f_719,
         this.backtrackReach,
         this.f_720,
         this.f_736,
         this.f_737,
         this.f_739,
         this.f_740,
         this.f_741,
         this.f_764
      );
   }

@Generated
   public void m_1064(long var1) {
      this.f_784 = var1;
   }

   public boolean m_1065() {
      return false;
   }

   public boolean m_1066(Entity var1) {
      return this.m_1013() && var1 == this.targetEntity;
   }

   @Generated
   public AhEvent2<AuraEvent> m_1067() {
      return this.f_772;
   }

@Generated
   public long m_1070() {
      return this.f_777;
   }

   private void m_1071() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      if (this.selectedRotation == var1.getZenithRotation() || var1.getActiveRotation() == var1.getZenithRotation()) {
         var1.clearRotation(var1.getZenithRotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(var1.getZenithRotation());
         var1.getZenithRotation().setTargetPosition(null);
         return;
      }
      if (this.selectedRotation == var1.getFtTestRotation() || var1.getActiveRotation() == var1.getFtTestRotation()) {
         this.releaseFtTest(var1);
         return;
      }
      if (this.selectedRotation == var1.getFtNewRotation() || var1.getActiveRotation() == var1.getFtNewRotation()) {
         var1.clearRotation(var1.getFtNewRotation());
         var1.getFtNewRotation().setTargetPosition(null);
         return;
      }
      if (this.selectedRotation == this.temporaryRotation || var1.getActiveRotation() == this.temporaryRotation || var1.isCompletedRotation(this.temporaryRotation)) {
         this.m_1158();
      } else if (this.selectedRotation != var1.getFuntimeSnapRotation() && var1.getActiveRotation() != var1.getFuntimeSnapRotation() && !var1.isCompletedRotation(var1.getFuntimeSnapRotation())) {
         if (this.selectedRotation == var1.getHvhRotation() || var1.getActiveRotation() == var1.getHvhRotation()) {
            var1.getHvhRotation().m_1801();
         }

         var1.selectRotation(null);
      } else {
         this.m_1098();
      }
   }

   private void releaseFtTest(RotationRegistry registry) {
      FtTestRotation rotation = registry.getFtTestRotation();
      registry.clearRotation(rotation);
      DimasikClient.m_9057().m_9052().m_6342().clearStrategy(rotation);
      rotation.m_1801();
      if (this.selectedRotation == rotation) this.selectedRotation = null;
   }

   @Generated
   public boolean m_1072() {
      return this.f_792;
   }

   @Generated
   public boolean m_1073() {
      return this.f_789;
   }

private boolean m_1075() {
      return !(this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP) || this.rotationModes.m_7568(ROTATION_FT_TEST))
         || this.targetEntity != null && this.isFuntimeTargetEligible(this.targetEntity);
   }

   /** The same cone is used for choosing a target and drawing the screen-space circle. */
   private boolean isFuntimeTargetEligible(LivingEntity target) {
      boolean ftTest = this.rotationModes.m_7568(ROTATION_FT_TEST);
      if (!ftTest && !this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP)) return true;
      if (target == null || f_11537.player == null) return false;
      float angle = ftTest ? this.ftTestFov.m_8768() : this.funtimeFov.m_8768();
      if (angle >= 360.0F) return true;
      Vec3 direction = target.getBoundingBox().getCenter().subtract(f_11537.player.getEyePosition());
      double lengthSquared = direction.lengthSqr();
      if (lengthSquared < 1.0E-8) return true;
      Vector2f camera = DimasikClient.m_9057().m_9052().m_6342().getCameraRotation();
      Vec3 view = Vec3.directionFromRotation(camera.y, camera.x);
      double dot = view.dot(direction) / Math.sqrt(lengthSquared);
      return dot >= Math.cos(Math.toRadians(angle * 0.5));
   }

   private void renderFuntimeFov(AimAssistEvent event) {
      boolean ftTest = this.rotationModes.m_7568(ROTATION_FT_TEST);
      if (!this.m_776() || (!ftTest && !this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP))
            || !(ftTest ? this.ftTestFovRender.m_8768() : this.funtimeFovRender.m_8768()) || event.m_6083() == null
            || f_11537.player == null || f_11537.level == null
            || f_11537.gui.screen() != null || f_11537.gui.hud.isHidden()) return;
      float angle = ftTest ? this.ftTestFov.m_8768() : this.funtimeFov.m_8768();
      if (angle >= 180.0F) return;
      float cameraFov = f_11537.gameRenderer.mainCamera().getFov();
      if (!Float.isFinite(cameraFov) || cameraFov <= 0.0F || cameraFov >= 180.0F) {
         cameraFov = f_11537.options.fov().get().floatValue();
      }
      double radius = Math.tan(Math.toRadians(angle * 0.5))
         / Math.tan(Math.toRadians(cameraFov * 0.5)) * f_11537.getWindow().getScreenHeight() * 0.5;
      if (!Double.isFinite(radius) || radius <= 0.0) return;
      float centerX = f_11537.getWindow().getScreenWidth() * 0.5F;
      float centerY = f_11537.getWindow().getScreenHeight() * 0.5F;
      float r = (float)radius;
      float scale = Math.max(2, f_11537.getWindow().getGuiScale());
      AimbotComponent5.m_4854(centerX - r, centerY - r, r * 2.0F, r * 2.0F,
         scale * 0.65F, r, AmbienceUtils.m_2303(255, 255, 255, 170));
   }

   @Generated
   public void m_1076(int var1) {
      this.f_775 = var1;
   }

@Generated
   public void m_1078(float var1) {
      this.f_783 = var1;
   }

   @Generated
   public long m_1082() {
      return this.f_784;
   }

@Generated
   public long m_1085() {
      return this.f_779;
   }

   @Generated
   public AhEvent2<AhEvent> m_1086() {
      return this.f_774;
   }

   @Generated
   public CheckboxSetting m_1087() {
      return this.f_741;
   }

   private void m_1088() {
      if (this.m_1027()) {
         Vec3 var1 = f_11537.player.getEyePosition();
         Vec3 var2 = this.targetEntity.position().add(0.0, this.targetEntity.getBbHeight() / 2.0F, 0.0);
         double var3 = var1.distanceTo(var2);
         HashSet<BlockPos> var5 = new HashSet<>();

         for (float var6 = 0.0F; var6 <= 1.0F; var6 += f_1103) {
            Vec3 var7 = AuraUtils.m_1303(var1, var2, var6);
            BlockPos var8 = BlockPos.containing(var7);
            if (!f_11537.level.getBlockState(var8).isAir()) {
               var5.add(var8);
            }
         }

         BlockPos var11 = null;

         for (BlockPos var14 : var5) {
            if (var11 != null && var11.equals(var14)) {
               var5.remove(var14);
               var11 = var14;
            } else if (var11 == null) {
               var11 = var14;
            }
         }

         for (BlockPos var15 : var5) {
            Vec3 var9 = var1.subtract(var2);
            Direction var10 = Direction.getApproximateNearest(var9);
            AimbotUtils.m_1295(new ServerboundPlayerActionPacket(Action.START_DESTROY_BLOCK, var15, var10));
            AimbotUtils.m_1295(new ServerboundPlayerActionPacket(Action.STOP_DESTROY_BLOCK, var15, var10));
         }
      }
   }

   @Generated
   public SliderSetting m_1090() {
      return this.f_732;
   }

   public void m_1091(AhEvent var1) {
      if (f_11537.gui.screen() == null && var1.m_2116() == 1 && var1.m_2117() == 295 && this.selectedRotation instanceof NeuroRotation var2 && var2.m_2680()) {
         AiTesterUtils.m_6731(f_995);
      }
   }

   @Generated
   public float m_1093() {
      return this.f_782;
   }

   public void m_1094(AiAimbotEvent var1) {
      if (!this.rotationModes.m_7568(f_996)) {
         if (this.selectedRotation != null
            && this.selectedRotation.getRotationSpeed() == RotationStrategy.Speed.MEDIUM
            && !this.rotationModes.m_7568(f_997)
            && !this.rotationModes.m_7568(f_998)) {
            this.m_1152();
         }
      } else {
         RotationRegistry var2 = DimasikClient.m_9057().m_9049().m_2813();
         if (this.selectedRotation != null
            && (this.selectedRotation.getRotationSpeed() == RotationStrategy.Speed.FAST || this.selectedRotation == var2.getElytraRotation())
            && this.m_1025(this.attackReach())) {
            this.m_1053();
         }
      }
   }

   @Generated
   public long m_1095() {
      return this.f_790;
   }

   @Generated
   public SliderSetting m_1096() {
      return this.f_723;
   }

   @Generated
   public ItemListSetting m_1097() {
      return this.f_738;
   }

   private void m_1098() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      RotationManager var2 = DimasikClient.m_9057().m_9052().m_6342();
      // Keep the player's free camera when the target disappears; player yaw/pitch
      // can still contain the silent Funtime rotation at this point.
      Vector2f var3 = new Vector2f(var2.getCameraRotation());
      FuntimeSnapRotation var4 = var1.getFuntimeSnapRotation();
      var1.clearRotation(var4);
      var2.clearStrategy(var4);
      var2.getCalculatedRotation().set(var3);
      var4.m_1801();
      if (f_11537.player != null) {
         f_11537.player.setYRot(var3.x);
         f_11537.player.setXRot(var3.y);
      }
   }

   @Generated
   public long m_1099() {
      return this.f_776;
   }

   @Generated
   public void m_1100(long var1) {
      this.f_777 = var1;
   }

   @Generated
   public void m_1101(boolean var1) {
      this.f_791 = var1;
   }

   public MaxDamageSelection getMaxDamageSelection() { return this.maxDamageSelection; }
   public boolean isMaxDamageEnabled() { return this.maxDamage.m_8768(); }
   public void setMaxDamageEnabled(boolean enabled) { this.maxDamage.m_823(enabled); }

   public void saveMaxDamage() {
      DimasikClient.m_9057().m_9049().m_2802().m_8851();
   }

   public int addMaxDamageFromHand(boolean offhand) {
      if (f_11537.player == null) return 0;
      var stack = offhand ? f_11537.player.getOffhandItem() : f_11537.player.getMainHandItem();
      if (stack.isEmpty()) {
         AiTesterUtils.m_6731("MaxDamage: возьми нужный предмет в " + (offhand ? "левую" : "правую") + " руку.");
         return 0;
      }
      String name = MaxDamageText.clean(stack.getHoverName().getString());
      if (name.isEmpty()) {
         AiTesterUtils.m_6731("MaxDamage: у предмета пустое название.");
         return 0;
      }
      boolean added = this.maxDamageSelection.add(name);
      this.setMaxDamageEnabled(true);
      this.saveMaxDamage();
      AiTesterUtils.m_6731("MaxDamage: " + (added ? "добавлен " : "уже добавлен ") + name
         + ". Включено. Убери предмет в инвентарь, возьми оружие и включи Aura.");
      return 1;
   }

   @Override
   public JsonObject m_782() {
      JsonObject config = super.m_782();
      JsonArray names = new JsonArray();
      this.maxDamageSelection.names().forEach(names::add);
      config.add("maxDamageItems", names);
      config.addProperty("maxDamageFilter", this.maxDamageSelection.filter());
      return config;
   }

   @Override
   public void m_791(JsonObject var1) {
      super.m_791(var1);
      this.maxDamageSelection.clear();
      // Old configs must not inherit an item list or enabled state from another config.
      if (!var1.has("maxDamageItems") && !var1.has("maxDamageFilter")) this.setMaxDamageEnabled(false);
      if (var1.has("maxDamageFilter") && var1.get("maxDamageFilter").isJsonPrimitive()
            && var1.getAsJsonPrimitive("maxDamageFilter").isString()) {
         this.maxDamageSelection.setFilter(var1.get("maxDamageFilter").getAsString());
      }
      if (var1.has("maxDamageItems") && var1.get("maxDamageItems").isJsonArray()) {
         for (var name : var1.getAsJsonArray("maxDamageItems")) {
            if (name.isJsonPrimitive() && name.getAsJsonPrimitive().isString()) {
               this.maxDamageSelection.add(name.getAsString());
            }
         }
      }
   }

   @Generated
   public MultiChoiceSetting m_1102() {
      return this.f_724;
   }

   @Generated
   public SliderSetting m_1103() {
      return this.f_737;
   }

   @Generated
   public float m_1104() {
      return this.f_780;
   }

private int slowFallingAxePreviousSlot = -1;
   private int slowFallingAxeInventorySlot = -1;
   private net.minecraft.client.player.LocalPlayer slowFallingAxePlayer;

   private boolean prepareSlowFallingAxe() {
      int axe = this.findShieldBreakAxe();
      if (axe < 0 || f_11537.player.getMainHandItem().getItem() instanceof AxeItem) return true;
      var player = f_11537.player;
      if (slowFallingAxePreviousSlot == -1) {
         slowFallingAxePreviousSlot = player.getInventory().selected;
         slowFallingAxePlayer = player;
      }
      if (axe < 9) {
         player.getInventory().selected = axe;
      } else {
         slowFallingAxeInventorySlot = axe;
         f_11537.gameMode.handleContainerInput(player.inventoryMenu.containerId,
               axe, player.getInventory().selected, ContainerInput.SWAP, player);
      }
      ((MultiPlayerGameModeMixin)f_11537.gameMode).syncSelectedSlot$drug();
      player.resetAttackStrengthTicker();
      return false;
   }

   private void restoreSlowFallingAxe() {
      if (slowFallingAxePreviousSlot != -1 && f_11537.player == slowFallingAxePlayer && f_11537.gameMode != null) {
         var player = f_11537.player;
         if (slowFallingAxeInventorySlot != -1) {
            f_11537.gameMode.handleContainerInput(player.inventoryMenu.containerId,
                  slowFallingAxeInventorySlot, slowFallingAxePreviousSlot, ContainerInput.SWAP, player);
         }
         player.getInventory().selected = slowFallingAxePreviousSlot;
         ((MultiPlayerGameModeMixin)f_11537.gameMode).syncSelectedSlot$drug();
      }
      slowFallingAxePreviousSlot = -1;
      slowFallingAxeInventorySlot = -1;
      slowFallingAxePlayer = null;
   }

   public void attackAfterMovement() {
      if (this.akbExperiment.isPending()) return;
      if (!this.m_776() || this.targetEntity == null || !this.targetEntity.isAlive()
            || this.targetEntity.level() != f_11537.level) return;
      if (!this.prepareSlowFallingAxe()) return;
      this.attackBeforeMovement();
   }

   public void m_1106(AhEvent3.Class_07sbU45IoaK910B1 var1) {
      // Combat actions are sent at the next tick's beginning, before movement.
   }

   private void attackBeforeMovement() {
      if (this.usesSentAttackRotation()) {
         this.ensureObservedMovementContext();
         if (f_11537.player != null && this.funtimeSentTick >= 0
               && (long) f_11537.player.tickCount - this.funtimeSentTick == 1)
            this.tryAttack(this.funtimeSentRotation, this.funtimeSentEyePosition);
         else countNeuro(NeuroAttackResult.NO_VIEW);
      } else {
         this.m_1163();
      }
   }

   @Generated
   public float m_1107() {
      return this.f_783;
   }

@Generated
   public SliderSetting m_1109() {
      return this.f_727;
   }

public boolean m_1111() {
      return this.targetEntity != null && (this.isMaceHelperMaceFall()
         ? this.isMaceHelperAttackReady(this.m_1140())
         : this.m_1075() && AuraUtils3.m_3380(
               this.targetEntity, this.f_738.m_7145(f_1035), this.f_738.m_7145(f_1036), false, true,
               this.attackReach(), this.m_1140(), this.f_738.m_7145(f_1037)));
   }

   @Generated
   public void m_1112(ItemListSetting var1) {
      this.f_738 = var1;
   }

   private void m_1113() {
      if (this.targetEntity != null && f_11537.gui.screen() == null) {
         Vec3 var1 = this.m_1133(this.targetEntity);
         float var2 = (float)Mth.wrapDegrees(Math.toDegrees(Math.atan2(var1.z, var1.x)) - f_1066);
         float var3 = (float)(-Math.toDegrees(Math.atan2(var1.y, Math.hypot(var1.x, var1.z))));
         float var4 = Mth.wrapDegrees(var2 - f_11537.player.getYRot());
         float var5 = Mth.wrapDegrees(var3 - f_11537.player.getXRot());
         if ((float)Math.hypot(var4, var5) > this.f_727.m_8768()) {
            this.f_776 = System.nanoTime();
         } else {
            long var6 = System.nanoTime();
            float var8 = this.f_776 == 0L ? 0.0F : (float)(var6 - this.f_776) / f_1067;
            this.f_776 = var6;
            var8 = Mth.clamp(var8, 0.0F, f_1068);
            if (!(var8 <= 0.0F)) {
               if (this.f_732.m_8768() > 0.0F) {
                  var4 += AuraUtils.m_1302(-this.f_732.m_8768(), this.f_732.m_8768());
               }

               if (this.f_733.m_8768() > 0.0F) {
                  var5 += AuraUtils.m_1302(-this.f_733.m_8768(), this.f_733.m_8768());
               }

               float var9 = this.f_726.m_8768() * this.f_728.m_8768();
               float var10 = var9 * this.f_729.m_8768();
               float var11 = this.f_730.m_8768();
               float var12 = Mth.clamp(var4 * var11, -var9, var9);
               float var13 = Mth.clamp(var5 * var11, -var10, var10);
               float var14 = this.f_731.m_8768();
               f_11537.player.turn(var12 * var8 / var14, var13 * var8 / var14);
            }
         }
      } else {
         this.f_776 = System.nanoTime();
      }
   }

   @Generated
   public LivingEntity m_1114() {
      return this.targetEntity;
   }

   @Generated
   public MultiChoiceSetting m_1115() {
      return this.rotationModes;
   }

   @Generated
   public boolean m_1116() {
      return this.f_791;
   }

   private Vec3 m_1118(LivingEntity var1) {
      Vec3 var2 = f_11537.player.getEyePosition();
      AABB var3 = var1.getBoundingBox();
      double var4 = Mth.clamp(var2.x, var3.minX, var3.maxX);
      double var6 = Mth.clamp(var2.z, var3.minZ, var3.maxZ);
      double var8 = var3.minY + (var3.maxY - var3.minY) * f_1090;
      return new Vec3(var4, var8, var6).subtract(var2);
   }

   @Generated
   public int m_1119() {
      return this.f_775;
   }

   @Generated
   public SliderSetting m_1120() {
      return this.f_719;
   }

   private void m_1122(AimAssistEvent3 var1) {
      this.m_1009();
   }

   @Generated
   public AhEvent2<AuraEvent2> m_1124() {
      return this.f_768;
   }

   @Generated
   public AhEvent2<AuraEvent3> m_1125() {
      return this.f_793;
   }

   @Generated
   public Aura.TemporaryRotation m_1126() {
      return this.temporaryRotation;
   }

   @Generated
   public SliderSetting m_1127() {
      return this.f_729;
   }

   public boolean m_1128() {
      if (this.rotationModes.m_7568(ROTATION_SPOOKY)
            || this.rotationModes.m_7568(ROTATION_SPOOKY_DUEL)
            || this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)
            || this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)
            || this.rotationModes.m_7568(ROTATION_SP2)) return false;
      if (!this.m_776() || !this.f_741.m_8768() || this.targetEntity == null || f_11537.player == null) {
         return false;
      } else {
         return this.rotationModes.m_7568(f_967) && !this.m_1075() ? false : !DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776();
      }
   }

   private void m_1130(Vec3 var1) {
      if (f_11537.player != null && this.targetEntity != null && var1 != null) {
         double var2 = var1.x;
         double var4 = var1.z;
         double[] var6 = this.m_1011(var2, var4);
         f_11537.player.setDeltaMovement(var6[0], f_11537.player.getDeltaMovement().y, var6[1]);
      }
   }

   @Generated
   public void m_1131(float var1) {
      this.f_785 = var1;
   }

   @Generated
   public float m_1132() {
      return this.f_788;
   }

   private Vec3 m_1133(LivingEntity var1) {
      Vec3 var2 = f_11537.player.getEyePosition();
      AABB var3 = var1.getBoundingBox();
      if (this.f_734.m_7568(f_1091)) {
         return var3.getCenter().subtract(var2);
      } else if (this.f_734.m_7568(f_1092)) {
         Vec3 var16 = new Vec3((var3.minX + var3.maxX) * f_1093, var3.maxY - var1.getEyeHeight(var1.getPose()) * f_1094, (var3.minZ + var3.maxZ) * f_1095);
         return var16.subtract(var2);
      } else if (this.f_734.m_7568(f_1096)) {
         double var15 = Mth.clamp(var2.x, var3.minX, var3.maxX);
         double var17 = Mth.clamp(var2.y, var3.minY, var3.maxY);
         double var18 = Mth.clamp(var2.z, var3.minZ, var3.maxZ);
         return new Vec3(var15, var17, var18).subtract(var2);
      } else {
         double var4 = Mth.clamp(var2.x, var3.minX, var3.maxX);
         double var6 = Mth.clamp(var2.z, var3.minZ, var3.maxZ);
         Vec3 var8 = f_11537.player.getViewVector(1.0F);
         double var9 = Math.hypot(var4 - var2.x, var6 - var2.z);
         double var11 = Math.hypot(var8.x, var8.z);
         double var13 = var11 > f_1097 ? var2.y + var8.y * (var9 / var11) : var3.minY + (var3.maxY - var3.minY) * f_1098;
         var13 = Mth.clamp(var13, var3.minY, var3.maxY);
         return new Vec3(var4, var13, var6).subtract(var2);
      }
   }

@Generated
   public void m_1136(long var1) {
      this.f_776 = var1;
   }

   public boolean usesZenithRotation() {
      return this.rotationModes.m_7568(ZENITH_FUNTIME) || this.rotationModes.m_7568(ZENITH_EXPLOIT);
   }

   public double zenithHoldFraction() {
      return this.rotationModes.m_7568(ZENITH_EXPLOIT) ? 1.0 : this.zenithHold.m_8768() / 100.0;
   }

   private void afterZenithHit() {
      if (usesZenithRotation()) {
         var registry = DimasikClient.m_9057().m_9049().m_2813();
         var manager = DimasikClient.m_9057().m_9052().m_6342();
         Vector2f angles = manager.getActiveStrategy() == registry.getZenithRotation()
               ? manager.getCalculatedRotation() : new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
         registry.getZenithRotation().afterAttack(this.rotationModes.m_7568(ZENITH_EXPLOIT), angles);
      }
   }

   private void selectRotationMode() {
      RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
      if (this.selectedRotation instanceof HolyWorldRotation holyWorld && !this.rotationModes.m_7568(ROTATION_HOLY_WORLD)) {
         registry.clearRotation(holyWorld);
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(holyWorld);
         holyWorld.m_1801();
         this.selectedRotation = null;
         this.holyWorldGroundAttackNanos = 0L;
      }
      if (this.selectedRotation == registry.getZenithRotation() && !usesZenithRotation()) {
         this.m_1071();
         this.selectedRotation = null;
      }
      if (this.selectedRotation == registry.getFtTestRotation() && !this.rotationModes.m_7568(ROTATION_FT_TEST)) {
         this.releaseFtTest(registry);
      }
      if (this.selectedRotation == registry.getFtNewRotation() && !this.rotationModes.m_7568(ROTATION_FT_NEW)) {
         registry.clearRotation(this.selectedRotation);
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(this.selectedRotation);
         this.selectedRotation.m_1801();
         this.selectedRotation = null;
      }
      if (this.rotationModes.m_7568(ROTATION_FT_LEGIT)) {
         if (this.selectedRotation != null || registry.getActiveRotation() != null) this.m_1071();
         this.selectedRotation = null;
         return;
      }
      if (!this.rotationModes.m_7568(ROTATION_SPOOKY) && this.selectedRotation == registry.getSpookyRotation()) {
         registry.getSpookyRotation().m_1801();
         registry.clearRotation(registry.getSpookyRotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(registry.getSpookyRotation());
         this.resetSprintRelease();
      }
      if (!this.rotationModes.m_7568(ROTATION_SPOOKY_DUEL)
            && (this.selectedRotation == registry.getSpookyDuelRotation()
                  || registry.getActiveRotation() == registry.getSpookyDuelRotation())) {
         registry.getSpookyDuelRotation().m_1801();
         registry.clearRotation(registry.getSpookyDuelRotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(registry.getSpookyDuelRotation());
         this.selectedRotation = null;
      }
      if (!this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)
            && (this.selectedRotation == registry.getSpookyAnkaRotation()
                  || registry.getActiveRotation() == registry.getSpookyAnkaRotation())) {
         registry.getSpookyAnkaRotation().m_1801();
         registry.clearRotation(registry.getSpookyAnkaRotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(registry.getSpookyAnkaRotation());
         Spooky2CritSystem.reset();
         this.selectedRotation = null;
      }
      if (!this.rotationModes.m_7568(ROTATION_SP2)
            && (this.selectedRotation == registry.getSp2Rotation() || registry.getActiveRotation() == registry.getSp2Rotation())) {
         registry.getSp2Rotation().m_1801();
         registry.clearRotation(registry.getSp2Rotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(registry.getSp2Rotation());
         this.selectedRotation = null;
      }
      if (!this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)
            && (this.selectedRotation == registry.getSpookyTestRotation()
                  || registry.getActiveRotation() == registry.getSpookyTestRotation())) {
         registry.getSpookyTestRotation().m_1801();
         registry.clearRotation(registry.getSpookyTestRotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(registry.getSpookyTestRotation());
         this.selectedRotation = null;
      }
      if (!this.rotationModes.m_7568(f_1006) && this.selectedRotation == this.temporaryRotation) {
         this.m_1158();
         this.selectedRotation = null;
      }

      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      if (!this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP) && (this.selectedRotation == var1.getFuntimeSnapRotation() || var1.getActiveRotation() == var1.getFuntimeSnapRotation())) {
         this.m_1098();
         this.selectedRotation = null;
      }

      if (!this.rotationModes.m_7568(ROTATION_HVH) && (this.selectedRotation == var1.getHvhRotation() || var1.getActiveRotation() == var1.getHvhRotation())) {
         var1.getHvhRotation().m_1801();
         if (var1.getActiveRotation() == var1.getHvhRotation()) {
            var1.selectRotation(null);
         }

         this.selectedRotation = null;
      }

      if (!this.rotationModes.m_7568(ROTATION_NEURO_V2)
            && (this.selectedRotation == var1.getToshibaNeuroRotation() || var1.getActiveRotation() == var1.getToshibaNeuroRotation())) {
         var1.clearRotation(var1.getToshibaNeuroRotation());
         DimasikClient.m_9057().m_9052().m_6342().clearStrategy(var1.getToshibaNeuroRotation());
         var1.getToshibaNeuroRotation().m_1801();
         this.selectedRotation = null;
      }

      if (this.rotationModes.m_7568(ROTATION_HVH)) {
         this.selectedRotation = var1.getHvhRotation();
      } else if (this.rotationModes.m_7568(ROTATION_SPOOKY_DUEL)) {
         this.selectedRotation = var1.getSpookyDuelRotation();
      } else if (this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)) {
         this.selectedRotation = var1.getSpookyAnkaRotation();
      } else if (this.rotationModes.m_7568(ROTATION_SP2)) {
         this.selectedRotation = var1.getSp2Rotation();
      } else if (this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)) {
         this.selectedRotation = var1.getSpookyTestRotation();
      } else if (this.rotationModes.m_7568(ROTATION_SPOOKY)) {
         this.selectedRotation = var1.getSpookyRotation();
      } else if (this.rotationModes.m_7568(ROTATION_REALLY_WORLD)) {
         this.selectedRotation = var1.getReallyWorldRotation();
      } else if ((this.rotationModes.m_7568(ROTATION_SMOOTH) || this.rotationModes.m_7568(ROTATION_SNAP)) && !f_11537.player.isFallFlying()) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getSmoothSnapRotation();
      } else if (this.rotationModes.m_7568(ROTATION_HOLY_WORLD)) {
         this.selectedRotation = var1.getHolyWorldRotation();
      } else if (usesZenithRotation()) {
         this.selectedRotation = var1.getZenithRotation();
      } else if (this.rotationModes.m_7568(ROTATION_FT_TEST)) {
         this.selectedRotation = var1.getFtTestRotation();
      } else if (this.rotationModes.m_7568(ROTATION_FT_NEW)) {
         this.selectedRotation = var1.getFtNewRotation();
      } else if (this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getFuntimeSnapRotation();
      } else if (this.rotationModes.m_7568(ROTATION_SLOTH)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getSlothRotation();
      } else if (this.rotationModes.m_7568(ROTATION_BMW)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getBmwRotation();
      } else if (this.rotationModes.m_7568(ROTATION_MAIN_BL_TEST)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getMainBLTestRotation();
      } else if (this.rotationModes.m_7568(LEGACY_FUNTIME_MODE)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getFuntimeRotation();
      } else if (this.rotationModes.m_7568(ROTATION_LEGIT) || this.rotationModes.m_7568(LEGACY_HUMAN_MODE)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getLegitRotation();
      } else if ((this.rotationModes.m_7568(ROTATION_SMOOTH) || this.rotationModes.m_7568(ROTATION_SNAP)) && f_11537.player.isFallFlying()) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getElytraRotation();
      } else if (this.rotationModes.m_7568(ROTATION_NEURO_V2)) {
         this.selectedRotation = var1.getToshibaNeuroRotation();
      } else if (this.rotationModes.m_7568(ROTATION_NEURO)) {
         this.selectedRotation = DimasikClient.m_9057().m_9049().m_2813().getNeuroRotation();
      }
   }

@Generated
   public void m_1139(float var1) {
      this.f_780 = var1;
   }

   private boolean m_1140() {
      ElytraTarget var1 = DimasikClient.m_9057().m_9049().m_2801().m_3574();
      return this.f_738.m_7145(f_1041) && (!var1.m_776() || f_11537.player == null || !f_11537.player.isFallFlying());
   }

@Generated
   public void m_1142(float var1) {
      this.f_786 = var1;
   }

   public boolean isTargetMovementCorrectionActive() {
      return this.m_776() && !this.f_767 && (this.f_739.m_7568(TARGET_CORRECTION) || this.f_739.m_7568(TARGET_CORRECTION_V2))
         && f_11537.player != null && f_11537.level != null
         && this.targetEntity != null && this.targetEntity.isAlive();
   }

   private void applyTargetMovementCorrection(AuraEvent2 input) {
      if (this.f_739.m_7568(TARGET_CORRECTION_V2)
            && (f_11537.gui.screen() != null || (input.m_7588() == 0.0F && input.m_7603() == 0.0F))) {
         return;
      }

      double dx = this.targetEntity.getX() - f_11537.player.getX();
      double dz = this.targetEntity.getZ() - f_11537.player.getZ();
      float targetYaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
      float difference = Mth.wrapDegrees(targetYaw - f_11537.player.getYRot());
      boolean forward = difference >= -67.5F && difference < 67.5F;
      boolean backward = difference >= 112.5F || difference < -112.5F;
      boolean left = difference >= -157.5F && difference < -22.5F;
      boolean right = difference >= 22.5F && difference < 157.5F;
      input.m_7587(forward);
      input.m_7597(backward);
      input.m_7599(left);
      input.m_7594(right);
      input.m_7590(forward ? 1.0F : backward ? -1.0F : 0.0F);
      input.m_7596(left ? 1.0F : right ? -1.0F : 0.0F);
   }

   public void m_1143(AuraEvent2 var1) {
      if (this.isTargetMovementCorrectionActive()) {
         this.applyTargetMovementCorrection(var1);
         return;
      }
      if (this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA) && this.targetEntity != null) {
         DimasikClient.m_9057().m_9049().m_2813().getSpookyAnkaRotation().applyStepOut(var1);
      }
      if (!this.f_767) {
         RotationStrategy var2 = DimasikClient.m_9057().m_9049().m_2813().getActiveRotation();
         if (var2 == null || !var2.m_7468()) {
            if (this.rotationModes.m_7568(f_1002) && this.f_739.m_7568(f_1003) && this.targetEntity != null) {
               this.m_1045(var1);
            } else if (this.f_739.m_7568(f_1004)) {
               AuraUtils5.m_4255(var1);
            } else if (this.f_739.m_7568(f_1005) && this.targetEntity != null) {
               Vec3 var3 = f_11537.player.getEyePosition();
               Vec3 var4 = this.targetEntity.position().add(0.0, this.targetEntity.getBbHeight() / 2.0F, 0.0);
               Vec3 var5 = var4.subtract(var3).normalize();
               float var6 = (float)Math.toDegrees(Math.atan2(-var5.x, var5.z));
               AuraUtils5.m_4265(var1, var6);
            }
         }
      }
   }

   @Generated
   public SliderSetting m_1144() {
      return this.f_730;
   }

   @Generated
   public ItemListSetting m_1146() {
      return this.f_740;
   }

   @Generated
   public float m_1147() {
      return this.f_786;
   }

   @Generated
   public RotationStrategy m_1148() {
      return this.selectedRotation;
   }

   public int m_1149(int var1) {
      if (this.targetEntity != null && var1 >= 0 && this.m_1075()) {
         ElytraTarget var2 = DimasikClient.m_9057().m_9049().m_2801().m_3574();
         float var3 = f_11537.player.isFallFlying()
               && var2.m_776()
               && this.targetEntity.isFallFlying()
               && AuraUtils.m_1306(this.targetEntity) > var2.m_5076().m_8768().floatValue()
               && var2.m_5086().m_8768()
            ? var2.m_5090().m_8768()
            : this.attackReach();
         return AuraUtils3.m_3381(this.targetEntity, this.f_738.m_7145(f_1032), this.f_738.m_7145(f_1033), true, var3, this.f_738.m_7145(f_1034), var1);
      } else {
         return -1;
      }
   }

   private void m_1152() {
      if (this.selectedRotation != null && this.targetEntity != null && this.canRotateTo(this.targetEntity) && !this.f_767) {
         if (this.selectedRotation instanceof HolyWorldRotation holyWorld) {
            holyWorld.track(this.targetEntity, this.getAttackReach(), this.f_738.m_7145(f_1104));
            DimasikClient.m_9057().m_9049().m_2813().selectRotation(holyWorld);
            return;
         }
         if (usesZenithRotation() && this.selectedRotation == DimasikClient.m_9057().m_9049().m_2813().getZenithRotation()) {
            this.selectedRotation.setTargetPosition(this.targetEntity.position());
            DimasikClient.m_9057().m_9049().m_2813().selectRotation(this.selectedRotation);
            return;
         }
         if (this.selectedRotation instanceof FtTestRotation ftTest) {
            ftTest.track(this.targetEntity, this.getAttackReach());
            DimasikClient.m_9057().m_9049().m_2813().selectRotation(ftTest);
            return;
         }
         if (this.selectedRotation instanceof FtNewRotation ftNew) {
            ftNew.track(this.targetEntity.getBoundingBox(), f_11537.player.getEyePosition());
            DimasikClient.m_9057().m_9049().m_2813().selectRotation(ftNew);
            return;
         }
         ElytraTarget var1 = DimasikClient.m_9057().m_9049().m_2801().m_3574();
         this.selectedRotation
            .setTargetPosition(
               var1.m_5099(this.targetEntity, this.targetEntity.position().add(0.0, this.targetEntity.getBbHeight() * 0.5F + (f_11537.player.isFallFlying() ? f_1064 : 0.0F), 0.0))
            );
         DimasikClient.m_9057().m_9049().m_2813().selectRotation(this.selectedRotation);
      }
   }

   public void m_1154(AhEvent3 var1) {
      this.releaseSpookyTestViewOnTargetDeath();
      this.zenithAttackDelay.tick(this.targetEntity != null && this.usesZenithRotation());
      var modules = DimasikClient.m_9057().m_9049().m_2801();
      boolean handlesSlowFalling = modules.m_3548().handlesSlowFalling();
      if (!handlesSlowFalling
            || this.targetEntity == null || !this.targetEntity.isBlocking() || this.findShieldBreakAxe() < 0) {
         this.restoreSlowFallingAxe();
      }
      this.mainBlAttackTicks = Math.min(this.mainBlAttackTicks + 1, 1000);

      // Spooky Anka: конфиг + per-tick состояние крит-системы (порт Toshiba).
      if (this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)) {
         Spooky2CritSystem.configure(
               this.f_738.m_7145(f_1020),
               this.f_764.m_8768()
         );
         Spooky2CritSystem.tick();
      }

      if (this.rotationModes.m_7568(f_983)) {
         this.m_1057();
      }

      if (this.targetEntity == null) {
         this.holyWorldGroundAttackNanos = 0L;
         if (rotationModes.m_7568(ROTATION_NEURO)) neuroNoTargetTicks++;
         this.resetSprintRelease();
         DimasikClient.m_9057().m_9049().m_2813().getSpookyRotation().m_1801();
         Spooky2CritSystem.reset();
         this.m_1014();
         this.m_1071();
      } else if (this.f_767) {
         this.m_1071();
         if (this.isMaceHelperMaceFall() || this.isAkbRwEnabled() || !handlesSlowFalling || modules.m_3590().usesAuraDescent()) {
            this.attackBeforeMovement();
         }
      } else {
         this.selectRotationMode();
         if (this.selectedRotation != null) {
            float var2 = this.attackReach();
            if (DimasikClient.m_9057().m_9049().m_2801().m_3590().m_776() || DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776()) {
               var2 = f_984;
            }

            boolean var3 = !this.rotationModes.m_7568(f_985) || this.m_1025(var2);
            if (this.rotationModes.m_7568(f_986)) {
               this.m_1071();
               this.selectedRotation = null;
            } else if (this.selectedRotation.getRotationSpeed() == RotationStrategy.Speed.SLOW && !this.rotationModes.m_7568(f_988) && !this.rotationModes.m_7568(f_989) && var3) {
               this.m_1152();
            }

            if (this.rotationModes.m_7568(f_990)) {
               if (this.shouldTrackMaceTarget()) {
                  this.m_1152();
               } else if (!f_11537.player.isFallFlying()) {
                  if (AuraUtils3.m_3380(
                     this.targetEntity, this.f_738.m_7145(f_991), this.f_738.m_7145(f_992), false, true, var2, this.m_1140(), this.f_738.m_7145(f_993)
                  )) {
                     this.f_775 = this.f_737.m_8768().intValue();
                  }

                  if (this.f_775 > 0) {
                     this.m_1152();
                     this.f_775--;
                  } else {
                     this.m_1071();
                  }
               }
            }
         }

         if (this.isMaceHelperMaceFall() || this.isAkbRwEnabled() || !handlesSlowFalling || modules.m_3590().usesAuraDescent()) {
            this.attackBeforeMovement();
         }
      }
   }

   @Generated
   public void m_1155(float var1) {
      this.f_788 = var1;
   }

   private void m_1158() {
      RotationRegistry var1 = DimasikClient.m_9057().m_9049().m_2813();
      RotationManager var2 = DimasikClient.m_9057().m_9052().m_6342();
      Vector2f var3 = f_11537.player == null ? new Vector2f(var2.getCalculatedRotation()) : new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      var2.getCameraRotation().set(var3);
      var1.clearRotation(this.temporaryRotation);
      var2.clearStrategy(this.temporaryRotation);
      var2.getCalculatedRotation().set(var3);
      if (f_11537.player != null) {
         f_11537.player.setYRot(var3.x);
         f_11537.player.setXRot(var3.y);
      }
   }

   @Generated
   public SliderSetting m_1159() {
      return this.f_736;
   }

   @Generated
   public MultiChoiceSetting m_1161() {
      return this.f_734;
   }

   @Generated
   public void m_1162(RotationStrategy var1) {
      this.selectedRotation = var1;
   }

   /** PvEvent runs after the cancellable outgoing-packet listeners accepted a packet. */
   private void observeAcceptedMovement(PvEvent event) {
      if (f_11537.player != null && f_11537.isSameThread()
            && (event.packet() instanceof net.minecraft.network.protocol.game.ServerboundUseItemPacket
                || event.packet() instanceof net.minecraft.network.protocol.game.ServerboundUseItemOnPacket)) {
         this.itemUsePlayer = f_11537.player;
         this.itemUseTick = f_11537.player.tickCount;
      }
      if (!(event.packet() instanceof ServerboundMovePlayerPacket movement)
            || f_11537.player == null || f_11537.level == null || f_11537.getConnection() == null
            || !f_11537.isSameThread()) return;
      this.ensureObservedMovementContext();
      if (this.observedMovementPosition == null) this.observedMovementPosition = f_11537.player.position();
      if (movement.hasPosition()) {
         this.observedMovementPosition = new Vec3(movement.getX(0.0), movement.getY(0.0), movement.getZ(0.0));
      }
      if (movement.hasRotation()) {
         this.observedMovementRotation = new Vector2f(movement.getYRot(0.0F), movement.getXRot(0.0F));
         this.rejectedMovementRotation = false;
      }
   }

   private void ensureObservedMovementContext() {
      if (this.observedMovementPlayer != f_11537.player || this.observedMovementLevel != f_11537.level
            || this.observedMovementConnection != f_11537.getConnection()) {
         this.resetObservedMovement();
         this.observedMovementPlayer = f_11537.player;
         this.observedMovementLevel = f_11537.level;
         this.observedMovementConnection = f_11537.getConnection();
      }
   }

   private void resetObservedMovement() {
      this.observedMovementPlayer = null;
      this.observedMovementConnection = null;
      this.observedMovementLevel = null;
      this.observedMovementPosition = null;
      this.observedMovementRotation = null;
      this.rejectedMovementRotation = false;
      this.funtimeSentTick = Integer.MIN_VALUE;
      this.neuroViewTarget = null;
      this.neuroViewBox = null;
   }

   private void onFuntimeMovementSent(AimbotEvent.Class_13dQBetjQQOBNsco event) {
      if (this.usesSentAttackRotation() && this.targetEntity != null && f_11537.player != null
         && !DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776()) {
          this.ensureObservedMovementContext();
          if (this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP) || this.rotationModes.m_7568(ROTATION_FT_TEST)
                || this.rotationModes.m_7568(ROTATION_FT_NEW)
                || this.usesZenithRotation() || this.rotationModes.m_7568(ROTATION_HOLY_WORLD) || this.rotationModes.m_7568(ROTATION_NEURO_V2)) {
            // sendPosition may emit no look packet, or another module may cancel it.
            // Use only a previously accepted look that matches this tick's requested view.
            boolean sameConnection = this.observedMovementPlayer == f_11537.player && this.observedMovementLevel == f_11537.level
               && this.observedMovementConnection == f_11537.getConnection();
            if (sameConnection && this.observedMovementRotation != null) {
               if (Math.abs(Mth.wrapDegrees(this.observedMovementRotation.x - event.m_7396())) > 1.0E-4F
                     || Math.abs(this.observedMovementRotation.y - event.m_7397()) > 1.0E-4F) return;
               Vec3 position = this.observedMovementPosition != null ? this.observedMovementPosition : event.m_7399();
               this.funtimeSentEyePosition = position.add(0.0, f_11537.player.getEyeHeight(), 0.0);
               this.funtimeSentRotation = new Vector2f(this.observedMovementRotation);
            } else {
               // If the view has not changed since enabling Aura, vanilla may not send a
               // look packet at all. Do not block that case unless a look was cancelled.
               if (this.rejectedMovementRotation) return;
               this.funtimeSentEyePosition = event.m_7399().add(0.0, f_11537.player.getEyeHeight(), 0.0);
               this.funtimeSentRotation = new Vector2f(event.m_7396(), event.m_7397());
            }
         } else {
            this.funtimeSentEyePosition = event.m_7399().add(0.0, f_11537.player.getEyeHeight(), 0.0);
            this.funtimeSentRotation = new Vector2f(event.m_7396(), event.m_7397());
         }
         this.funtimeSentTick = f_11537.player.tickCount;
         neuroViewTarget = rotationModes.m_7568(ROTATION_NEURO) ? targetEntity : null;
         neuroViewBox = neuroViewTarget == null ? null : neuroViewTarget.getBoundingBox();
      }
   }

   private void m_1163() {
      this.tryAttack(null, null);
   }

   private void onZenithServerCorrection(AntiServerSwapEvent event) {
      if (event.m_1581() || !(event.m_5619() instanceof ClientboundPlayerPositionPacket)) return;
      var connection = f_11537.getConnection();
      f_11537.execute(() -> {
         if (this.m_776() && this.usesZenithRotation() && connection == f_11537.getConnection()) {
            this.zenithAttackDelay.onCorrection();
         }
      });
   }

   public boolean isMainBlAttackReady() {
      if (this.targetEntity == null || f_11537.player == null || f_11537.gameMode == null || !this.m_1075()) return false;
      if (f_11537.player.isUsingItem() && !f_11537.player.isBlocking() && this.f_738.m_7145(f_1019)) return false;
      if (!MainBLTestCombatPolicy.inReach(f_11537.player.getEyePosition(), this.targetEntity.getBoundingBox(), this.getAttackReach())) return false;
      var airStuck = DimasikClient.m_9057().m_9049().m_2801().m_3590();
      if (airStuck.usesAuraDescent() || airStuck.is360Mode() && this.f_738.m_7145(f_1020)) {
         return airStuck.canRequestAuraDescent() && this.airStuckAttackCharged(this.getAttackReach(), true);
      }
      // Shield disabling needs an aligned axe hit, not a charged falling critical.
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3548().handlesSlowFalling()
            && this.findShieldBreakAxe() >= 0) return this.shieldBreaker.ready(f_11537.player.tickCount);
      if (this.isMaceHelperMaceFall()) return this.isMaceHelperAttackReady(false);
      var player = f_11537.player;
      boolean slowFalling = player.hasEffect(MobEffects.SLOW_FALLING) && !player.onGround();
      boolean criticalBlocked = player.onGround() || player.onClimbable() || player.isPassenger()
            || player.hasEffect(MobEffects.BLINDNESS) || player.hasEffect(MobEffects.LEVITATION)
            || player.isInWater() || player.isInLava() || player.isMobilityRestricted()
            || player.isFallFlying() || player.getAbilities().flying;
      boolean criticalPossible = (slowFalling
            ? DimasikClient.m_9057().m_9049().m_2801().m_3548().canSlowFallingCritical()
            : player.fallDistance > 0.0) && player.getDeltaMovement().y < 0.0 && !criticalBlocked;
      float charge = player.getAttackStrengthScale(0.5F);
      if (!MainBLTestCombatPolicy.criticalReady(this.requiresMainBlCriticalHit(), criticalPossible, charge)) return false;
      boolean freeCam = DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776();
      if (!MainBLTestCombatPolicy.charged(charge, this.mainBlAttackTicks,
            player.getCooldowns().isOnCooldown(player.getMainHandItem()), player.isFallFlying() || freeCam || slowFalling,
            player.getAbilities().flying, criticalPossible, player.fallDistance, player.getMainHandItem().is(Items.MACE))) return false;
      return player.onGround() || player.isInWater() || player.isInLava()
            || (slowFalling && player.getDeltaMovement().y < 0.0) || criticalPossible || criticalBlocked;
   }

   private boolean requiresMainBlCriticalHit() {
      return MainBLTestCombatPolicy.requiresCritical(this.f_738.m_7145(f_1020), this.f_738.m_7145(f_1021),
            f_11537.player.onGround(), f_11537.options.keyJump.isDown() || f_11537.player.input.keyPresses.jump());
   }

   private boolean canCommitMainBlAttack() {
      // Scheduling must be allowed while sprinting so it can request the release.
      // The final attack, including the ordinary sprint mode, must wait for that release.
      return this.isMainBlAttackReady() && (this.isMaceHelperMaceFall() || this.sprintMode.m_7568("None") || this.sprintMode.m_7568("HVH")
            || MainBLTestCombatPolicy.sprintAllowsCritical(this.requiresMainBlCriticalHit(),
            f_11537.player.isSprinting(), f_11537.player.wasSprinting));
   }

   private boolean usesSentAttackRotation() {
      return usesZenithRotation() || this.rotationModes.m_7568(ROTATION_HOLY_WORLD) || this.rotationModes.m_7568(ROTATION_NEURO) || this.rotationModes.m_7568(ROTATION_NEURO_V2) || this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP) || this.rotationModes.m_7568(ROTATION_MAIN_BL_TEST)
            || this.rotationModes.m_7568(ROTATION_FT_TEST)
            || this.rotationModes.m_7568(ROTATION_FT_NEW)
            || this.rotationModes.m_7568(ROTATION_SPOOKY)
            || this.rotationModes.m_7568(ROTATION_SPOOKY_DUEL)
            || this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)
            || this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)
            || this.rotationModes.m_7568(ROTATION_SP2);
   }

   public boolean isReallyWorldAttackReady() {
      return this.targetEntity != null && f_11537.player != null && f_11537.level != null
         && f_11537.gameMode != null
         && (this.isMaceHelperMaceFall() ? this.isMaceHelperAttackReady(false)
            : AuraUtils3.m_3380(this.targetEntity, this.f_738.m_7145(f_1020), this.f_738.m_7145(f_1021),
               false, true, this.getAttackReach(), false, this.f_738.m_7145(f_1022)));
   }

   private boolean isAkbRwEnabled() {
      return this.m_776() && this.akbRw.m_8768() && this.rotationModes.m_7568(ROTATION_REALLY_WORLD)
         && f_11537.getCurrentServer() != null
         && ReverseKnockbackExperiment.supportsAddress(f_11537.getCurrentServer().ip);
   }

   private boolean canPrepareAkb() {
      var player = f_11537.player;
      return this.isAkbRwEnabled() && player != null && f_11537.level != null && f_11537.getConnection() != null
         && f_11537.gameMode != null && f_11537.gui.screen() == null && player.isAlive()
         && this.targetEntity instanceof net.minecraft.world.entity.player.Player && this.targetEntity.isAlive()
         && this.targetEntity.level() == f_11537.level && player.onGround() && !player.isPassenger()
         && !player.isInWater() && !player.isInLava() && !player.onClimbable() && !player.isFallFlying()
         && !player.getAbilities().flying && !player.isUsingItem() && !player.hasEffect(MobEffects.BLINDNESS)
         && !player.getMainHandItem().is(Items.MACE) && player.getAttackStrengthScale(0.5F) > 0.9F
         && !DimasikClient.m_9057().m_9049().m_2801().m_3548().handlesSlowFalling()
         && !((dev.dimasik.client.system.combat.CriticalsAccess)player).dimas$isInWeb()
         && !DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776()
         && !DimasikClient.m_9057().m_9049().m_2801().m_3590().m_776()
         && MainBLTestCombatPolicy.inReach(player.getEyePosition(), this.targetEntity.getBoundingBox(), Math.min(3.0F, this.attackReach()))
         && player.hasLineOfSight(this.targetEntity) && this.isReallyWorldAttackReady();
   }

   /** Called after ordinary rotation handlers; changes only this tick's normal movement packet. */
   public void prepareAkbMovement(AimbotEvent event) {
      if (event.m_1581() || this.akbExperiment.isPending() || !this.canPrepareAkb()) return;
      var player = f_11537.player;
      // Reverse-facing movement must not carry forward sprint from the preceding tick.
      if (player.isSprinting() || player.wasSprinting || AuraUtils5.m_4263()) return;
      float reach = Math.min(3.0F, this.attackReach());
      if (!AuraUtils2.m_6784(event.m_7396(), event.m_7397(), reach, this.targetEntity, false)) return;
      float reverseYaw = ReverseKnockbackExperiment.pullYaw(this.targetEntity.getX() - player.getX(), this.targetEntity.getZ() - player.getZ());
      if (this.akbExperiment.prepare(f_11537.getConnection(), this.targetEntity, player.tickCount, reverseYaw)) {
         event.m_7395(reverseYaw);
      }
   }

   public void onAkbMovementSent(AimbotEvent event) {
      if (f_11537.player == null) {
         this.akbExperiment.reset();
      } else {
         this.akbExperiment.movementSent(f_11537.getConnection(), this.targetEntity, f_11537.player.tickCount, event.m_7396());
      }
   }

   private boolean performAuraAttack(Vec3 ftTestHit) {
      var player = f_11537.player;
      var connection = f_11537.getConnection();
      var target = this.targetEntity;
      boolean[] attacked = {false};
      this.sendingMaceAttack = this.isMaceHelperMaceFall();
      try {
         this.maxDamageManager.attack(() -> {
         if (f_11537.player != player || f_11537.getConnection() != connection || this.targetEntity != target
               || target == null || !target.isAlive() || target.level() != f_11537.level || f_11537.gameMode == null) return;
         if (!this.hasClearFtLegitAttackRay()) return;
         if (!this.isAkbRwEnabled() || !this.akbExperiment.canAttack(connection, target, player.tickCount)) {
            if (this.akbExperiment.isPending()) return;
            if (this.sprintMode.m_7568("HVH") && player.wasSprinting) {
               player.setSprinting(false);
               player.wasSprinting = false;
               if (connection != null) connection.send(new ServerboundPlayerCommandPacket(player, ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
            }
            f_11537.gameMode.attack(player, target);
            attacked[0] = true;
            this.akbExperiment.normalAttackCompleted();
            return;
         }
         attacked[0] = this.akbExperiment.attack(connection, target, player.tickCount, new ReverseKnockbackExperiment.AttackAccess() {
            public float localYaw() { return player.getYRot(); }
            public void localYaw(float yaw) { player.setYRot(yaw); }
            public void sprint(boolean sprinting) {
               player.setSprinting(sprinting);
               player.wasSprinting = sprinting;
               if (f_11537.player == player && f_11537.getConnection() == connection) {
                  connection.send(new ServerboundPlayerCommandPacket(player, sprinting
                     ? ServerboundPlayerCommandPacket.Action.START_SPRINTING : ServerboundPlayerCommandPacket.Action.STOP_SPRINTING));
               }
            }
            public void attack() { f_11537.gameMode.attack(player, target); }
         });
         });
      } finally {
         this.sendingMaceAttack = false;
      }
      if (attacked[0] && this.rotationModes.m_7568(ROTATION_SP2)) {
         DimasikClient.m_9057().m_9049().m_2813().getSp2Rotation().onAttack();
      }
      if (attacked[0] && this.rotationModes.m_7568(ROTATION_HOLY_WORLD)) {
         this.holyWorldGroundAttackNanos = 0L;
      }
      if (attacked[0] && ftTestHit != null && f_11537.player == player && this.targetEntity == target) {
         DimasikClient.m_9057().m_9049().m_2813().getFtTestRotation().recordAttack(ftTestHit);
      }
      if (attacked[0] && this.rotationModes.m_7568(ROTATION_NEURO_V2)) {
         DimasikClient.m_9057().m_9049().m_2813().getToshibaNeuroRotation().recordAttack(target);
      }
      return attacked[0];
   }

   private MaceHelper maceHelper() {
      return DimasikClient.m_9057().m_9049().m_2801().m_3591();
   }

   /** True while MaceHelper owns the mace slot or a mace smash is in progress. */
   public boolean isMaceHelperMaceFall() {
      var player = f_11537.player;
      MaceHelper helper = this.maceHelper();
      return player != null && helper != null && helper.m_776()
            && player.getMainHandItem().is(Items.MACE)
            && (helper.isSwapped() || (!player.onGround() && player.fallDistance > 0.0F));
   }

   private boolean hasMaceInInventory() {
      if (f_11537.player == null) return false;
      for (int slot = 0; slot < 36; slot++) {
         if (f_11537.player.getInventory().getItem(slot).is(Items.MACE)) return true;
      }
      return false;
   }

   /** Wait for the mace and, when enabled, a damage-boosting fall. */
   private boolean maceHelperBlocksAttack() {
      var player = f_11537.player;
      MaceHelper helper = this.maceHelper();
      if (player == null || helper == null || !helper.m_776() || this.targetEntity == null) return false;
      if (!this.hasMaceInInventory()) return false;
      boolean maceMode = helper.isSwapped() || (player.fallDistance > 2.0F && helper.autoSwap.m_8768());
      if (!maceMode) return false;
      boolean flightLike = player.isFallFlying() || player.getAbilities().flying
            || DimasikClient.m_9057().m_9049().m_2801().m_3460().m_776();
      if (helper.boostDamage.m_8768() && player.fallDistance <= 1.5F) return !flightLike;
      // Attack as soon as the target is reachable: waiting for the last tick can
      // miss the airborne attack window, especially during a fast fall.
      if (!flightLike && !MaceUtil.isHoldingMace()) {
         return true;
      }
      return false;
   }

   private float maceHelperSearchRange(float original) {
      var player = f_11537.player;
      MaceHelper helper = this.maceHelper();
      if (player == null || helper == null || !helper.m_776() || f_11537.level == null) return original;
      if (!this.hasMaceInInventory()) return original;
      boolean landing = MaceUtil.findLandingPosition(player, f_11537.level)
            .map(pos -> player.getY() - pos.y > 2.0).orElse(false);
      return landing ? original + 10.0F : original;
   }

   public float getRotationReach() {
      return this.maceHelperSearchRange(this.attackReach() + this.f_720.m_8768());
   }

   public boolean shouldTrackMaceTarget() {
      var player = f_11537.player;
      if (player == null || this.targetEntity == null || !this.targetEntity.isAlive()) return false;
      MaceHelper helper = this.maceHelper();
      return helper != null && helper.m_776()
            && (helper.isSwapped() || (!player.onGround() && player.fallDistance > 0.0F))
            && player.distanceToSqr(this.targetEntity) <= (double)this.getRotationReach() * (double)this.getRotationReach();
   }

   public boolean isMaceHelperManaging(LivingEntity target) {
      return this.m_776() && this.targetEntity == target
            && (this.sendingMaceAttack || this.isMaceHelperMaceFall() || this.maceHelperBlocksAttack());
   }

   private boolean isMaceHelperAttackReady(boolean checkCameraAim) {
      var player = f_11537.player;
      if (player == null || this.targetEntity == null) return false;
      MaceHelper helper = this.maceHelper();
      if (helper == null || !helper.m_776()) return false;
      if (player.onGround() || player.isFallFlying() || player.getDeltaMovement().y >= 0.0
            || !player.getMainHandItem().is(Items.MACE)) return false;
      if (player.getCooldowns().isOnCooldown(player.getMainHandItem())) return false;
      if (this.maceHelperBlocksAttack()) return false;
      float reach = this.getAttackReach();
      if (!MainBLTestCombatPolicy.inReach(player.getEyePosition(), this.targetEntity.getBoundingBox(), reach)) return false;
      return !checkCameraAim || AuraUtils2.m_6784(
            player.getViewYRot(f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
            player.getViewXRot(f_11537.getDeltaTracker().getGameTimeDeltaPartialTick(true)),
            reach, this.targetEntity, false);
   }

   public float attackReach() {
      Backtrack backtrack = DimasikClient.m_9057().m_9049().m_2801().m_3539();
      return backtrack != null && backtrack.m_776()
            ? this.backtrackReach.m_8768() : this.f_719.m_8768();
   }

   private float getAttackReach() {
      ElytraTarget elytra = DimasikClient.m_9057().m_9049().m_2801().m_3574();
      return f_11537.player.isFallFlying() && elytra.m_776() && this.targetEntity.isFallFlying()
            && AuraUtils.m_1306(this.targetEntity) > elytra.m_5076().m_8768().floatValue() && elytra.m_5086().m_8768()
            ? elytra.m_5090().m_8768() : this.attackReach();
   }

   public float getMainBlAttackReach() {
      return this.getAttackReach();
   }

   public long getLastAuraAttackNanos() {
      return this.lastAuraAttackNanos;
   }

   public int getAuraHitCounter() {
      return this.auraHitCounter;
   }

   private boolean zenithSprintExempt() {
      return f_11537.player.isInWater() || f_11537.player.isInLava() || f_11537.player.isSwimming()
            || f_11537.player.isFallFlying() || f_11537.player.onClimbable()
            || f_11537.player.getAbilities().flying || f_11537.player.isPassenger()
            || f_11537.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
            || f_11537.player.hasEffect(net.minecraft.world.effect.MobEffects.LEVITATION);
   }

   private boolean zenithSprintReadySoon() {
      if (this.targetEntity == null || f_11537.player == null || f_11537.level == null) return false;
      if (f_11537.player.isUsingItem() && !f_11537.player.isBlocking() && this.f_738.m_7145(f_1019)) return false;
      return AuraUtils3.m_3381(this.targetEntity, this.f_738.m_7145(f_1020), this.f_738.m_7145(f_1021),
            true, this.getAttackReach(), this.f_738.m_7145(f_1022), 1) >= 0;
   }

   private boolean prepareLegitSprintAttack() {
      if (this.isAkbRwEnabled() && (this.canPrepareAkb() || this.akbExperiment.isPending())) {
         boolean ready = this.legitSprintReset.prepareAttack(f_11537.player.tickCount,
               f_11537.player.isSprinting(), f_11537.player.wasSprinting);
         if (!ready) f_11537.player.setSprinting(false);
         return ready;
      }
      if (this.isMaceHelperMaceFall() || this.sprintMode.m_7568("HVH") || this.sprintMode.m_7568("None") || zenithSprintExempt()
            || !this.f_738.m_7145(f_1020)
            || this.f_738.m_7145(f_1021) && f_11537.player.onGround() && !f_11537.options.keyJump.isDown()) return true;
      return !f_11537.player.wasSprinting;
   }

   public boolean usesLegitSprint() {
      return this.isAkbRwEnabled() && (this.canPrepareAkb() || this.akbExperiment.isPending());
   }

   public boolean isSpTestEnabled() {
      return this.m_776() && this.rotationModes.m_7568(ROTATION_SPOOKY) && this.spTest.m_8768();
   }

   private void resetSprintRelease() {
      this.legitSprintReset.reset();
   }

   public boolean isLegitSprintResetActive() {
      if (this.usesLegitSprint() && f_11537.player != null)
         return this.legitSprintReset.isActive(f_11537.player.tickCount);
      return this.m_776() && this.targetEntity != null && f_11537.player != null && !zenithSprintExempt()
            && this.sprintMode.m_7568("Normal") && !f_11537.player.onGround() && zenithSprintReadySoon();
   }

   public void applyLegitSprintInput(AuraEvent2 input) {
      if (f_11537.player == null || !this.m_776() || this.targetEntity == null) return;
      if (this.usesLegitSprint()) {
         if (this.legitSprintReset.applyInput(f_11537.player.tickCount, input)) f_11537.player.setSprinting(false);
         return;
      }
      if (zenithSprintExempt() || this.sprintMode.m_7568("None")) return;
      boolean sprintKey = input.m_7591();
      boolean forward = input.m_7595();
      if (this.sprintMode.m_7568("SuperLegit")) {
         if (!f_11537.player.onGround() && (f_11537.player.fallDistance <= 0.0
               || f_11537.player.getAttackStrengthScale(0.0F) >= 1.0F)) {
            sprintKey = false;
            if (f_11537.player.isSprinting()) forward = false;
         }
      } else if (!f_11537.player.onGround() && zenithSprintReadySoon()) {
         if (this.sprintMode.m_7568("Legit")) {
            sprintKey = false;
            if (f_11537.player.isSprinting()) forward = false;
         } else if (this.sprintMode.m_7568("Normal")) {
            if (f_11537.player.isSprinting()) f_11537.player.setSprinting(false);
            sprintKey = false;
         }
      }
      if (!sprintKey) input.m_7593(false);
      if (!forward) {
         input.m_7587(false);
         input.m_7590(input.m_7589() ? -1.0F : 0.0F);
      }
   }

   private boolean hasClearFtLegitAttackRay() {
      if (!this.rotationModes.m_7568(ROTATION_FT_LEGIT) || this.f_738.m_7145(f_1104)) return true;
      if (this.targetEntity == null || f_11537.player == null || f_11537.level == null) return false;
      Vec3 eye = f_11537.player.getEyePosition();
      Vector2f view = new Vector2f(f_11537.player.getYRot(), f_11537.player.getXRot());
      // Trace to the real hitbox entry, so an enlarged HitBox cannot protrude through a wall.
      return HitboxAimPoint.rayIntersection(eye, view, this.targetEntity.getBoundingBox(), this.getAttackReach())
         .filter(hit -> f_11537.level.clip(new ClipContext(eye, hit,
            ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, f_11537.player)).getType() == HitResult.Type.MISS)
         .isPresent();
   }

   private final long[] neuroChecks = new long[NeuroAttackResult.values().length];
   private long neuroNoTargetTicks;
   private long neuroMissBoth, neuroLostIntersection, neuroUnpairedMiss;

   public void showNeuroChecks() {
      StringBuilder report = new StringBuilder();
      for (NeuroAttackResult result : NeuroAttackResult.values()) {
         long count = neuroChecks[result.ordinal()];
         if (count > 0) report.append(" | ").append(result.label).append("=").append(count);
      }
      if (report.isEmpty() && neuroNoTargetTicks == 0 && !rotationModes.m_7568(ROTATION_NEURO)) return;
      AiTesterUtils.m_6731("[Neuro] Проверки атак с включения Aura" + (report.isEmpty() ? " | проверок=0" : report)
         + " | тиков без цели=" + neuroNoTargetTicks);
      if (neuroMissBoth + neuroLostIntersection + neuroUnpairedMiss > 0)
         AiTesterUtils.m_6731("[Neuro] Луч мимо | мимо оба раза=" + neuroMissBoth
            + " | был на цели=" + neuroLostIntersection + " | без пары=" + neuroUnpairedMiss);
   }

   private void countNeuro(NeuroAttackResult result) {
      if (rotationModes.m_7568(ROTATION_NEURO)) neuroChecks[result.ordinal()]++;
   }

   private boolean checkAuraReadiness(LivingEntity target, boolean crit, boolean smartCrit, boolean commit,
         boolean flight, float reach, boolean cameraAim, boolean delay) {
      var result = AuraUtils3.attackReadiness(target, crit, smartCrit, commit, flight, reach, cameraAim, delay);
      if (result != NeuroAttackResult.READY) countNeuro(result);
      return result == NeuroAttackResult.READY;
   }

   private boolean airStuckAttackCharged(float reach, boolean mainBlTest) {
      var player = f_11537.player;
      return this.targetEntity.isAlive() && this.targetEntity.level() == f_11537.level
         && MainBLTestCombatPolicy.inReach(player.getEyePosition(), this.targetEntity.getBoundingBox(),
            Math.min(reach, player.entityInteractionRange()))
         && player.getAttackStrengthScale(0.5F) > 0.9F
         && !player.getCooldowns().isOnCooldown(player.getMainHandItem())
         && (mainBlTest ? this.mainBlAttackTicks >= 2
            : player.getAttackStrengthScale(1.5F) > 0.92F && AuraUtils3.attackDelayReady(this.f_738.m_7145(f_1022)));
   }

   private void tryAttack(Vector2f sentRotation, Vec3 sentEyePosition) {
      var modules = DimasikClient.m_9057().m_9049().m_2801();
      boolean recentUse = f_11537.player != null && this.itemUsePlayer == f_11537.player
            && (long) f_11537.player.tickCount - this.itemUseTick >= 0
            && (long) f_11537.player.tickCount - this.itemUseTick <= 1;
      boolean holdingUsedItem = f_11537.player != null && this.itemUsePlayer == f_11537.player
            && f_11537.player.isUsingItem();
      if (recentUse || holdingUsedItem || dev.dimasik.client.system.inventory.ItemUseCoordinator.isBusy()
            || modules.m_3479().isUsingBoundItem() || modules.m_3410().isUsingBoundItem()
            || modules.m_3518().isUsingBoundItem() || modules.m_3543().isUsingBoundItem()) {
         countNeuro(NeuroAttackResult.ITEM);
         this.f_791 = false;
         return;
      }
      if (this.targetEntity == null || f_11537.player == null || f_11537.level == null || f_11537.gameMode == null) {
         countNeuro(NeuroAttackResult.STATE);
         this.f_791 = false;
         return;
      }
      boolean maceAttack = this.isMaceHelperMaceFall();
      var airStuck = modules.m_3590();
      boolean airStuck360 = airStuck.usesAuraDescent() || airStuck.is360Mode() && this.f_738.m_7145(f_1020);
      if (this.usesZenithRotation() && this.zenithAttackDelay.blocksAttack()) {
         this.f_791 = false;
         return;
      }
      // This also gates shield breaking and remains active with the generic aim check disabled.
      if (!this.hasClearFtLegitAttackRay()) {
         countNeuro(NeuroAttackResult.WALL);
         this.f_791 = false;
         return;
      }
      ReverseKnockbackExperiment.AttackRoute akbRoute = this.akbExperiment.route(
         this.isAkbRwEnabled(), this.canPrepareAkb(),
         ReverseKnockbackExperiment.isPullAligned(this.akbExperiment.yaw(),
            this.targetEntity.getX() - f_11537.player.getX(), this.targetEntity.getZ() - f_11537.player.getZ()),
         f_11537.getConnection(), this.targetEntity, f_11537.player.tickCount);
      if (akbRoute == ReverseKnockbackExperiment.AttackRoute.WAIT) {
         countNeuro(NeuroAttackResult.OTHER);
         this.f_791 = false;
         return;
      }
      Criticals criticals = DimasikClient.m_9057().m_9049().m_2801().m_3548();
      if (!airStuck360 && !maceAttack && criticals.handlesSlowFalling() && !criticals.canSlowFallingCritical()) {
         countNeuro(NeuroAttackResult.CRIT);
         this.f_791 = false;
         return;
      }
      boolean funtimeSnap = this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP);
      boolean ftTest = this.rotationModes.m_7568(ROTATION_FT_TEST);
      boolean mainBlTest = this.rotationModes.m_7568(ROTATION_MAIN_BL_TEST);
      boolean spookyAnka = this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA);
      boolean neuroAim = this.rotationModes.m_7568(ROTATION_NEURO);
      boolean neuroV2Aim = this.rotationModes.m_7568(ROTATION_NEURO_V2);
      boolean holyWorld = this.rotationModes.m_7568(ROTATION_HOLY_WORLD);
      boolean checkHitboxRay = this.usesZenithRotation() || holyWorld || this.rotationModes.m_7568(ROTATION_FT_NEW);
      // These modes validate the actual outgoing ray below. An interpolated camera ray can
      // still miss during a turn and must not veto the already validated packet rotation.
      boolean checkCameraAim = !funtimeSnap && !ftTest && !mainBlTest && !neuroAim && !neuroV2Aim && !checkHitboxRay
         && (this.rotationModes.m_7568(ROTATION_FT_LEGIT) || this.m_1140());
      if (this.usesSentAttackRotation() && (sentRotation == null || sentEyePosition == null)) {
         countNeuro(NeuroAttackResult.NO_VIEW);
         this.f_791 = false;
         return;
      }
      // Spooky Anka: строгий гейт — не бить на отвороте / до подтверждения прицела.
      if (spookyAnka
            && !DimasikClient.m_9057().m_9049().m_2813().getSpookyAnkaRotation()
                  .isAimReady(this.targetEntity, this.getAttackReach())) {
         this.f_791 = false;
         return;
      }
      if (!DimasikClient.m_9057().m_9049().m_2801().m_3544().m_5580()) {
         if (!this.m_1075()) {
            this.f_791 = false;
         } else {
            float var2 = this.getAttackReach();
            Vec3 ftTestHit = null;
            if (checkHitboxRay) {
               Vec3 hit = HitboxAimPoint.rayIntersection(sentEyePosition, sentRotation,
                     this.targetEntity.getBoundingBox(), var2).orElse(null);
               if (hit == null || (!this.f_738.m_7145(f_1104)
                     && f_11537.level.clip(new ClipContext(sentEyePosition, hit, ClipContext.Block.OUTLINE,
                           ClipContext.Fluid.NONE, f_11537.player)).getType() != HitResult.Type.MISS)) {
                  this.f_791 = false;
                  return;
               }
            }
            if (ftTest) {
               RotationRegistry registry = DimasikClient.m_9057().m_9049().m_2813();
               if (registry.getActiveRotation() == registry.getFtTestRotation()) {
                  ftTestHit = registry.getFtTestRotation().attackPoint(this.targetEntity, sentEyePosition, sentRotation,
                        var2, this.f_738.m_7145(f_1104));
               }
               if (ftTestHit == null) {
                  this.f_791 = false;
                  return;
               }
            }
            if (this.rotationModes.m_7568(ROTATION_SPOOKY)
                  && !DimasikClient.m_9057().m_9049().m_2813().getSpookyRotation()
                        .isAligned(this.targetEntity, sentEyePosition, sentRotation, var2)) {
               this.f_791 = false;
               return;
            }
            if (this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)
                  && !DimasikClient.m_9057().m_9049().m_2813().getSpookyTestRotation()
                        .isAligned(this.targetEntity, sentEyePosition, sentRotation, var2)) {
               this.f_791 = false;
               return;
            }
            if (funtimeSnap && !DimasikClient.m_9057().m_9049().m_2813().getFuntimeSnapRotation()
               .canAttack(this.targetEntity, sentEyePosition, sentRotation, var2)) {
               this.f_791 = false;
               return;
            }
            // Validate the outgoing ray at every distance, even when the generic aim checkbox is off.
            if (mainBlTest && !DimasikClient.m_9057().m_9049().m_2813().getMainBLTestRotation()
                  .isAligned(this.targetEntity, sentEyePosition, sentRotation, var2)) {
               this.f_791 = false;
               return;
            }
            if (neuroV2Aim && !DimasikClient.m_9057().m_9049().m_2813().getToshibaNeuroRotation()
                  .canAttack(this.targetEntity, sentEyePosition, sentRotation, var2, this.f_738.m_7145(f_1104), this.funtimeSentTick)) {
               this.f_791 = false;
               return;
            }
            // Neuro: attack only with the rotation already sent in the movement packet.
            if (neuroAim) {
               var ray = DimasikClient.m_9057().m_9049().m_2813().getNeuroRotation()
                  .attackResult(this.targetEntity, sentEyePosition, sentRotation, var2, this.funtimeSentTick);
               if (ray != NeuroAttackResult.READY) {
                  if (ray == NeuroAttackResult.MISS) {
                     if (neuroViewTarget != targetEntity || neuroViewBox == null) neuroUnpairedMiss++;
                     else if (HitboxAimPoint.rayIntersection(sentEyePosition, sentRotation, neuroViewBox,
                           Math.min(var2, f_11537.player.entityInteractionRange())).isPresent()) neuroLostIntersection++;
                     else neuroMissBoth++;
                  }
                  countNeuro(ray);
                  this.f_791 = false;
                  return;
               }
            }
            if (!f_11537.player.isUsingItem() || f_11537.player.isBlocking() || !this.f_738.m_7145(f_1019)) {
               // MaceHelper owns the falling smash; do not send a normal weapon hit while it swaps.
               if (!maceAttack && this.maceHelperBlocksAttack()) {
                  countNeuro(NeuroAttackResult.OTHER);
                  this.f_791 = false;
                  return;
               }
               if (airStuck360) {
                  var player = f_11537.player;
                  boolean charged = this.airStuckAttackCharged(var2, mainBlTest);
                  boolean fallingCrit = criticals.handlesSlowFalling()
                     ? criticals.canSlowFallingCritical() : player.fallDistance > 0.0;
                  if (!charged || !airStuck.hasSyncedAuraDescent() || !fallingCrit) {
                     if (charged) airStuck.requestAuraDescent();
                     countNeuro(NeuroAttackResult.CRIT);
                     this.f_791 = false;
                     return;
                  }
               }
               if (!airStuck360 && !criticals.handlesSlowFalling() && this.tryShieldBreak(sentEyePosition, var2, ftTestHit)) {
                  countNeuro(this.f_791 ? NeuroAttackResult.ATTACK : NeuroAttackResult.SHIELD);
                  return;
               }
               // Anka: fallCheck выключен в Toshiba — крит-решение принимает Spooky2CritSystem.
               this.f_791 = maceAttack ? this.isMaceHelperAttackReady(checkCameraAim) : mainBlTest ? this.isMainBlAttackReady() : checkAuraReadiness(
                  this.targetEntity,
                  !spookyAnka && this.f_738.m_7145(f_1020),
                  !spookyAnka && this.f_738.m_7145(f_1021),
                  false, true, var2, checkCameraAim, this.f_738.m_7145(f_1022)
               );
               // Spooky Anka: собственный крит-гейт (порт SpookyTime) вместо обычного fallCheck.
               if (this.f_791 && spookyAnka && !airStuck360 && !maceAttack && !criticals.handlesSlowFalling() && !Spooky2CritSystem.shouldCritAttack()) {
                  this.f_791 = false;
               }
               if (this.f_791) {
                  // Keep the ground-hit delay out of the short falling attack window.
                  if (holyWorld && !maceAttack && f_11537.player.onGround()) {
                     long now = System.nanoTime();
                     if (this.holyWorldGroundAttackNanos == 0L) {
                        this.holyWorldGroundAttackNanos = now
                           + java.util.concurrent.ThreadLocalRandom.current().nextLong(20_000_000L, 101_000_000L);
                     }
                     if (now - this.holyWorldGroundAttackNanos < 0L) {
                        this.f_791 = false;
                        return;
                     }
                  }
                  boolean fallingCritical = funtimeSnap && this.f_738.m_7145(f_1020)
                     && !f_11537.player.onGround() && f_11537.player.fallDistance > 0.0;
                  if (funtimeSnap && !maceAttack && !fallingCritical
                        && !DimasikClient.m_9057().m_9049().m_2813().getFuntimeSnapRotation().attackDelayElapsed()) {
                     this.f_791 = false;
                     return;
                  }
                  if (!this.prepareLegitSprintAttack()) {
                     countNeuro(NeuroAttackResult.SPRINT);
                     this.f_791 = false;
                     return;
                  }
                  // Consume the cooldown only after sprint release succeeds and an attack will be sent.
                  if (!maceAttack && !mainBlTest && !checkAuraReadiness(this.targetEntity,
                        !spookyAnka && this.f_738.m_7145(f_1020),
                        !spookyAnka && this.f_738.m_7145(f_1021),
                        true, true, var2, checkCameraAim, this.f_738.m_7145(f_1022))) {
                     this.f_791 = false;
                     return;
                  }
                  this.m_1088();
                  if (this.f_738.m_7145(f_1023) && f_11537.player.isBlocking()) {
                     f_11537.player.releaseUsingItem();
                  }

                  if (mainBlTest && !this.canCommitMainBlAttack()) {
                     this.f_791 = false;
                     return;
                  }
                  Vec3 var4 = f_11537.player.getDeltaMovement();
                  if (!this.performAuraAttack(ftTestHit)) {
                     countNeuro(NeuroAttackResult.OTHER);
                     this.f_791 = false;
                     return;
                  }
                  countNeuro(NeuroAttackResult.ATTACK);
                  f_11537.player.swing(InteractionHand.MAIN_HAND);
                  this.afterZenithHit();
                  this.lastAuraAttackNanos = System.nanoTime();
                  this.auraHitCounter++;
                  this.mainBlAttackTicks = 0;
                  if (spookyAnka) {
                     DimasikClient.m_9057().m_9049().m_2813().getSpookyAnkaRotation().onAttack();
                     Spooky2CritSystem.onAttack();
                  }
                  if ((this.rotationModes.m_7568(f_1024) || this.rotationModes.m_7568(f_1025))
                     && DimasikClient.m_9057().m_9049().m_2801().m_3552().m_776()
                     && !f_11537.player.isFallFlying()) {
                     this.m_1130(var4);
                  }

                  if (this.rotationModes.m_7568(f_1027)) {
                     DimasikClient.m_9057().m_9049().m_2813().getFuntimeSnapRotation().beginReturn();
                  }
               }
            } else countNeuro(NeuroAttackResult.ITEM);
         }
      } else countNeuro(NeuroAttackResult.OTHER);
   }

@Generated
   public AhEvent2<AiAimbotEvent> m_1166() {
      return this.f_773;
   }

   private int findShieldBreakAxe() {
      if (!this.f_738.m_7145(f_1026) || this.targetEntity == null || f_11537.player == null
            || !this.targetEntity.isBlocking() || !this.targetEntity.getUseItem().is(Items.SHIELD)) return -1;
      var inventory = f_11537.player.getInventory();
      return ShieldBreakController.findAxe(inventory.selected, f_11537.player.containerMenu == f_11537.player.inventoryMenu,
            slot -> inventory.getItem(slot).getItem() instanceof AxeItem);
   }

   private boolean tryShieldBreak(Vec3 sentEye, double reach, Vec3 ftTestHit) {
      int axeSlot = this.findShieldBreakAxe();
      if (axeSlot < 0) return false;
      this.f_791 = false;
      Vec3 eye = sentEye != null ? sentEye : f_11537.player.getEyePosition();
      if (!this.shieldBreaker.ready(f_11537.player.tickCount)
            || !MainBLTestCombatPolicy.inReach(eye, this.targetEntity.getBoundingBox(), reach)
            || f_11537.player.getCooldowns().isOnCooldown(f_11537.player.getInventory().getItem(axeSlot))) return true;
      if (!this.usesSentAttackRotation() && this.m_1140()
            && !AuraUtils2.m_6784(f_11537.player.getYRot(), f_11537.player.getXRot(), reach, this.targetEntity, false)) return true;
      if ((this.rotationModes.m_7568(ROTATION_SPOOKY) || this.rotationModes.m_7568(ROTATION_SPOOKY_TEST))
            && !this.prepareLegitSprintAttack()) return true;
      if (f_11537.player.isBlocking()) {
         if (!this.f_738.m_7145(f_1023)) return true;
         f_11537.gameMode.releaseUsingItem(f_11537.player);
      }
      boolean[] attackSent = {false};
      boolean attacked = this.shieldBreaker.attack(f_11537.player.tickCount, axeSlot, new ShieldBreakController.Access() {
         public int selectedSlot() { return f_11537.player.getInventory().selected; }
         public boolean isAxe(int slot) { return f_11537.player.getInventory().getItem(slot).getItem() instanceof AxeItem; }
         public void selectAndSync(int slot) {
            f_11537.player.getInventory().selected = slot;
            ((MultiPlayerGameModeMixin)f_11537.gameMode).syncSelectedSlot$drug();
         }
         public void swapWithHotbar(int inventorySlot, int hotbarSlot) {
            f_11537.gameMode.handleContainerInput(f_11537.player.inventoryMenu.containerId,
                  inventorySlot, hotbarSlot, ContainerInput.SWAP, f_11537.player);
         }
         public void attack() {
            attackSent[0] = Aura.this.performAuraAttack(ftTestHit);
            if (attackSent[0]) {
               f_11537.player.swing(InteractionHand.MAIN_HAND);
               Aura.this.afterZenithHit();
            }
         }
      });
      if (attacked && attackSent[0]) {
         this.f_791 = true;
         this.lastAuraAttackNanos = System.nanoTime();
         this.auraHitCounter++;
         this.mainBlAttackTicks = 0;
         this.legitSprintReset.reset();
         if (this.rotationModes.m_7568(ROTATION_FUNTIME_SNAP)) {
            DimasikClient.m_9057().m_9049().m_2813().getFuntimeSnapRotation().beginReturn();
         }
      }
      return true;
   }

@Generated
   public int m_1173() {
      return this.f_778;
   }

   public void m_1174(AuraEvent var1) {
      if (!this.rotationModes.m_7568(f_999)) {
         this.m_1057();
         if (this.selectedRotation != null
            && this.selectedRotation.getRotationSpeed() == RotationStrategy.Speed.FAST
            && !this.rotationModes.m_7568(f_1000)
            && !this.rotationModes.m_7568(f_1001)) {
            this.m_1152();
         }
      }
   }

   public void m_1175(AuraEvent3 var1) {
      if (!usesZenithRotation() && !this.rotationModes.m_7568(ROTATION_FT_TEST)
            && !this.rotationModes.m_7568(ROTATION_SPOOKY)
            && !this.rotationModes.m_7568(ROTATION_SPOOKY_DUEL)
            && !this.rotationModes.m_7568(ROTATION_SPOOKY_ANKA)
            && !this.rotationModes.m_7568(ROTATION_SPOOKY_TEST)
            && !this.rotationModes.m_7568(ROTATION_SP2)
            && this.m_1027() && !this.f_791) {
         Vector2f var10000 = var1.m_5615();
         var10000.x = var10000.x + f_994;
      }
   }

   private static final class TemporaryRotation extends RotationStrategy {
      public final Vector2f f_718 = new Vector2f();

      public TemporaryRotation() {
         super(Vec3.ZERO);
      }

      public void m_1005(float var1, float var2) {
         this.f_718.set(var1, var2);
      }

      @Override
      public Vector2f calculateRotation(Vector2f var1, Vector2f var2) {
         return new Vector2f(var2);
      }

      @Override
      public Vector2f getTargetRotation() {
         return new Vector2f(this.f_718);
      }
   }
}

