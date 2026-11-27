package dev.dimasik.client.system.neural;

/** First result of a client-side attack check. */
public enum NeuroAttackResult {
    READY("готово"), NO_VIEW("нет свежего поворота"), STATE("цель/модель не готова"),
    RANGE("дистанция"), MISS("луч мимо"), WALL("преграда"), COOLDOWN("кулдаун"),
    CRIT("ожидание крита"), ITEM("использование предмета"), SPRINT("ожидание спринта"),
    OTHER("прочее"), SHIELD("работа со щитом"), ATTACK("атака клиента");

    public final String label;
    NeuroAttackResult(String label) { this.label = label; }
}
