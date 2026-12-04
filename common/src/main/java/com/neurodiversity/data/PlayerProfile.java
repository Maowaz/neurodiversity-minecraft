package com.neurodiversity.data;

import com.neurodiversity.core.AdhdType;
import com.neurodiversity.core.AsdProfile;
import com.neurodiversity.core.Diagnosis;
import com.neurodiversity.core.SymptomPace;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.RandomSource;

/** All persistent per-player state. Stored in the overworld SavedData. */
public final class PlayerProfile {
    public static final int COURSE_DAYS = 7;

    public static final String MED_ATOMOXETINE = "atomoxetine";
    public static final String MED_CONCERTA = "concerta";

    public static final String RX_WHITE = "white";
    public static final String RX_RED = "red";

    private Diagnosis diagnosis = Diagnosis.NONE;
    private AdhdType adhdType;
    private AsdProfile asdProfile;
    private boolean symptomsEnabled = true;
    private SymptomPace symptomPace = SymptomPace.NORMAL;
    private boolean scaleUsed;
    private boolean guideGiven;
    private boolean starterGiven;
    private long firstJoinDay = -1;

    private long firstPrescriptionDay = -1;
    private long lastPrescriptionDay = -1;
    private int prescriptionCount;
    private String pendingColor = "";
    private String pendingMed = "";
    private long pendingDay = -1;

    private String medType = "";
    private long courseStartDay = -1;
    private long lastDoseDay = -1;
    private int dosesTaken;
    private long sideEffectDay = -1;
    private final List<String> sideEffects = new ArrayList<>();
    private long lastDrowsyDay = -1;
    private boolean concertaDrowsy;
    private long cycleDay = -1;

    public boolean isDiagnosed() {
        return diagnosis != Diagnosis.NONE;
    }

    public boolean hasAdhd() {
        return diagnosis.hasAdhd();
    }

    public boolean hasAsd() {
        return diagnosis.hasAsd();
    }

    public Diagnosis diagnosis() {
        return diagnosis;
    }

    public AdhdType adhdType() {
        return adhdType;
    }

    public AsdProfile asdProfile() {
        return asdProfile;
    }

    public boolean symptomsEnabled() {
        return symptomsEnabled;
    }

    public void setSymptomsEnabled(boolean enabled) {
        this.symptomsEnabled = enabled;
    }

    public SymptomPace symptomPace() {
        return symptomPace == null ? SymptomPace.NORMAL : symptomPace;
    }

    public void setSymptomPace(SymptomPace symptomPace) {
        this.symptomPace = symptomPace == null ? SymptomPace.NORMAL : symptomPace;
    }

    public boolean scaleUsed() {
        return scaleUsed;
    }

    public void setScaleUsed(boolean scaleUsed) {
        this.scaleUsed = scaleUsed;
    }

    public boolean guideGiven() {
        return guideGiven;
    }

    public void setGuideGiven(boolean given) {
        this.guideGiven = given;
    }

    public boolean starterGiven() {
        return starterGiven;
    }

    public void setStarterGiven(boolean given) {
        this.starterGiven = given;
    }

    public long firstJoinDay() {
        return firstJoinDay;
    }

    public void setFirstJoinDay(long day) {
        if (firstJoinDay < 0) {
            firstJoinDay = day;
        }
    }

    /**
     * Assigns the diagnosis exactly once (unless reset with an admin command).
     * ADHD presentations are uniform; ASD receives exactly two random B categories.
     */
    public void assign(Diagnosis diagnosis, RandomSource random) {
        this.diagnosis = diagnosis;
        this.adhdType = diagnosis.hasAdhd() ? AdhdType.roll(random) : null;
        this.asdProfile = diagnosis.hasAsd() ? AsdProfile.random(random) : null;
    }

    public void reset() {
        Diagnosis old = diagnosis;
        diagnosis = Diagnosis.NONE;
        adhdType = null;
        asdProfile = null;
        scaleUsed = false;
        pendingColor = "";
        pendingMed = "";
        pendingDay = -1;
        firstPrescriptionDay = -1;
        lastPrescriptionDay = -1;
        prescriptionCount = 0;
        medType = "";
        courseStartDay = -1;
        lastDoseDay = -1;
        dosesTaken = 0;
        sideEffectDay = -1;
        sideEffects.clear();
        lastDrowsyDay = -1;
        concertaDrowsy = false;
        cycleDay = -1;
        guideGiven = old != Diagnosis.NONE ? guideGiven : false;
        starterGiven = old != Diagnosis.NONE ? starterGiven : false;
    }

    public long firstPrescriptionDay() {
        return firstPrescriptionDay;
    }

    public long lastPrescriptionDay() {
        return lastPrescriptionDay;
    }

    public int prescriptionCount() {
        return prescriptionCount;
    }

    public boolean redUnlocked(long currentDay) {
        return prescriptionCount > 0 && firstPrescriptionDay >= 0 && currentDay >= firstPrescriptionDay + COURSE_DAYS;
    }

    public String pendingColor() {
        return pendingColor;
    }

    public String pendingMed() {
        return pendingMed;
    }

    public long pendingDay() {
        return pendingDay;
    }

    public boolean hasPendingPrescription() {
        return !pendingColor.isEmpty() && pendingDay >= 0;
    }

    /** Called when a doctor issues a working prescription (advances the appointment). */
    public void issuePrescription(String color, String med, long day) {
        if (firstPrescriptionDay < 0) {
            firstPrescriptionDay = day;
        }
        lastPrescriptionDay = day;
        prescriptionCount++;
        pendingColor = color;
        pendingMed = med;
        pendingDay = day;
    }

    /** Re-issue the same pending paper after it was lost; does not advance the appointment. */
    public boolean matchesPending(String color, String med) {
        return pendingColor.equals(color) && pendingMed.equals(med);
    }

    public void clearPendingPrescription() {
        pendingColor = "";
        pendingMed = "";
        pendingDay = -1;
    }

    public long nextAppointmentDay() {
        if (lastPrescriptionDay < 0) {
            return 0;
        }
        return lastPrescriptionDay + COURSE_DAYS;
    }

    public boolean canBookAppointment(long day) {
        if (hasPendingPrescription()) {
            return false;
        }
        return lastPrescriptionDay < 0 || day >= nextAppointmentDay();
    }

    public String medType() {
        return medType;
    }

    public long courseStartDay() {
        return courseStartDay;
    }

    public long lastDoseDay() {
        return lastDoseDay;
    }

    public int dosesTaken() {
        return dosesTaken;
    }

    public boolean courseActive(long day) {
        return !medType.isEmpty() && courseStartDay >= 0 && day <= courseStartDay + COURSE_DAYS - 1;
    }

    public long cycleDay() {
        return cycleDay;
    }

    public int courseDay(long day) {
        return courseStartDay < 0 ? -1 : (int) (day - courseStartDay);
    }

    public boolean tookDoseOn(long day) {
        return lastDoseDay == day;
    }

    public void startCourseIfNeeded(String med, long day, long cycle) {
        if (!courseActive(day)) {
            startNewCourse(med, day, cycle);
        }
    }

    public void startNewCourse(String med, long day, long cycle) {
        medType = med;
        courseStartDay = day;
        cycleDay = cycle;
        lastDoseDay = -1;
        dosesTaken = 0;
        sideEffectDay = -1;
        sideEffects.clear();
        concertaDrowsy = false;
        lastDrowsyDay = -1;
    }

    public void recordDose(String med, long day, long cycle, List<String> effects) {
        startCourseIfNeeded(med, day, cycle);
        if (cycle >= 0) {
            cycleDay = cycle;
        }
        medType = med;
        lastDoseDay = day;
        dosesTaken++;
        sideEffectDay = day;
        sideEffects.clear();
        sideEffects.addAll(effects);
    }

    public List<String> sideEffectsFor(long day) {
        if (sideEffectDay == day) {
            return sideEffects;
        }
        return Collections.emptyList();
    }

    public List<String> allSideEffects() {
        return Collections.unmodifiableList(sideEffects);
    }

    public boolean concertaDrowsy() {
        return concertaDrowsy;
    }

    public long lastDrowsyDay() {
        return lastDrowsyDay;
    }

    public void triggerConcertaDrowsy(long day) {
        concertaDrowsy = true;
        lastDrowsyDay = day;
    }

    public void clearConcertaDrowsy() {
        concertaDrowsy = false;
    }

    public float medicationSymptomFactor(long day) {
        if (!courseActive(day) || !tookDoseOn(day)) {
            return 1.0F;
        }
        if (MED_CONCERTA.equals(medType)) {
            return 0.45F;
        }
        int courseDay = courseDay(day);
        return courseDay >= 2 ? 0.6F : 0.85F;
    }

    public List<String> displayLines() {
        List<String> lines = new ArrayList<>();
        if (!isDiagnosed()) {
            lines.add("§7尚未完成诊断选择。使用 §e/neuro choose <adhd|asd|both>§7 或重新登录以打开选择界面。");
            return lines;
        }
        lines.add("§f诊断：§l" + diagnosis.color() + diagnosis.label());
        if (hasAdhd()) {
            lines.add("§fADHD 表现型：§6" + (adhdType == null ? "未记录" : adhdType.label()));
        }
        if (hasAsd() && asdProfile != null) {
            lines.add("§fASD 类别：§b" + asdProfile.shortSummary());
            if (asdProfile.has(com.neurodiversity.core.AsdSubfeature.SPECIAL_INTEREST) && asdProfile.interest() != null) {
                lines.add("§f特殊兴趣：§d" + asdProfile.interest().label());
            }
        }
        lines.add("§7症状模拟：" + (symptomsEnabled ? "§a开启" : "§c已暂停"));
        lines.add("§7症状节奏：§e" + symptomPace().label() + " §8· " + symptomPace().description());
        lines.add("§7量表使用：" + (scaleUsed ? "§a已使用" : "§c未使用"));
        if (hasPendingPrescription()) {
            lines.add("§f待取药处方：§e" + (RX_RED.equals(pendingColor) ? "红色（专注达）" : "白色（托莫西汀）")
                    + " §7开具于第 " + pendingDay + " 天");
        }
        if (!medType.isEmpty()) {
            String medLabel = MED_CONCERTA.equals(medType) ? "专注达（哌甲酯缓释）" : "托莫西汀";
            lines.add("§f当前用药：§d" + medLabel + " §7已服 " + dosesTaken + " 次");
            if (courseStartDay >= 0) {
                lines.add("§7本疗程起始：第 " + courseStartDay + " 天（可用 7 天）");
            }
        }
        lines.add("§7下次可复诊：§e" + (lastPrescriptionDay < 0 ? "随时（首诊）" : "第 " + nextAppointmentDay() + " 天之后"));
        if (hasAsd()) {
            lines.add("§7社交负荷会影响你与村民/玩家的互动；与村民交易会变得更困难。");
        }
        return lines;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("diagnosis", diagnosis.name());
        if (adhdType != null) {
            tag.putString("adhdType", adhdType.name());
        }
        if (asdProfile != null) {
            tag.put("asd", asdProfile.save());
        }
        tag.putBoolean("symptoms", symptomsEnabled);
        tag.putString("symptomPace", symptomPace().name());
        tag.putBoolean("scaleUsed", scaleUsed);
        tag.putBoolean("guideGiven", guideGiven);
        tag.putBoolean("starterGiven", starterGiven);
        tag.putLong("firstJoinDay", firstJoinDay);
        tag.putLong("firstRxDay", firstPrescriptionDay);
        tag.putLong("lastRxDay", lastPrescriptionDay);
        tag.putInt("rxCount", prescriptionCount);
        tag.putString("pendingColor", pendingColor);
        tag.putString("pendingMed", pendingMed);
        tag.putLong("pendingDay", pendingDay);
        tag.putString("medType", medType);
        tag.putLong("courseStart", courseStartDay);
        tag.putLong("lastDoseDay", lastDoseDay);
        tag.putInt("doses", dosesTaken);
        tag.putLong("sideEffectDay", sideEffectDay);
        ListTag effects = new ListTag();
        for (String effect : sideEffects) {
            effects.add(StringTag.valueOf(effect));
        }
        tag.put("sideEffects", effects);
        tag.putLong("lastDrowsyDay", lastDrowsyDay);
        tag.putBoolean("concertaDrowsy", concertaDrowsy);
        tag.putLong("cycleDay", cycleDay);
        return tag;
    }

    public static PlayerProfile load(CompoundTag tag) {
        PlayerProfile p = new PlayerProfile();
        p.diagnosis = Diagnosis.byName(tag.getString("diagnosis"));
        p.adhdType = AdhdType.byName(tag.getString("adhdType"));
        if (tag.contains("asd", Tag.TAG_COMPOUND)) {
            p.asdProfile = AsdProfile.load(tag.getCompound("asd"));
        }
        if (p.diagnosis.hasAsd() && p.asdProfile == null) {
            p.asdProfile = new AsdProfile();
        }
        p.symptomsEnabled = !tag.contains("symptoms") || tag.getBoolean("symptoms");
        p.symptomPace = tag.contains("symptomPace")
                ? SymptomPace.byName(tag.getString("symptomPace")) : SymptomPace.NORMAL;
        p.scaleUsed = tag.getBoolean("scaleUsed");
        p.guideGiven = tag.getBoolean("guideGiven");
        p.starterGiven = tag.getBoolean("starterGiven");
        p.firstJoinDay = tag.contains("firstJoinDay") ? tag.getLong("firstJoinDay") : -1;
        p.firstPrescriptionDay = tag.contains("firstRxDay") ? tag.getLong("firstRxDay") : -1;
        p.lastPrescriptionDay = tag.contains("lastRxDay") ? tag.getLong("lastRxDay") : -1;
        p.prescriptionCount = tag.getInt("rxCount");
        p.pendingColor = tag.getString("pendingColor");
        p.pendingMed = tag.getString("pendingMed");
        p.pendingDay = tag.contains("pendingDay") ? tag.getLong("pendingDay") : -1;
        p.medType = tag.getString("medType");
        p.courseStartDay = tag.contains("courseStart") ? tag.getLong("courseStart") : -1;
        p.lastDoseDay = tag.contains("lastDoseDay") ? tag.getLong("lastDoseDay") : -1;
        p.dosesTaken = tag.getInt("doses");
        p.sideEffectDay = tag.contains("sideEffectDay") ? tag.getLong("sideEffectDay") : -1;
        ListTag effects = tag.getList("sideEffects", Tag.TAG_STRING);
        for (int i = 0; i < effects.size(); i++) {
            p.sideEffects.add(effects.getString(i));
        }
        p.lastDrowsyDay = tag.contains("lastDrowsyDay") ? tag.getLong("lastDrowsyDay") : -1;
        p.concertaDrowsy = tag.getBoolean("concertaDrowsy");
        p.cycleDay = tag.contains("cycleDay") ? tag.getLong("cycleDay") : -1;
        return p;
    }
}
