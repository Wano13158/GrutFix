package com.grut.grutfix.dex;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/* JADX INFO: loaded from: classes.dex */
public final class DexScanner {
    private static final String ARRAY_LIST_CLASS = "Ljava/util/ArrayList;";
    private static final String CANVAS_CLASS = "Landroid/graphics/Canvas;";
    private static final String CHAR_SEQUENCE_CLASS = "Ljava/lang/CharSequence;";
    private static final String CONTEXT_CLASS = "Landroid/content/Context;";
    private static final String FRAME_LAYOUT_CLASS = "Landroid/widget/FrameLayout;";
    private static final String GET_FILE_CLASS = "Lorg/telegram/tgnet/TLRPC$TL_upload_getFile;";
    private static final String IMAGE_RECEIVER_CLASS = "Lorg/telegram/messenger/ImageReceiver;";
    private static final String IMAGE_VIEW_CLASS = "Landroid/widget/ImageView;";
    private static final String LINEAR_LAYOUT_CLASS = "Landroid/widget/LinearLayout;";
    private static final int MIN_SUB_SETTINGS_HITS = 4;
    private static final int[] OP_SIZE = new int[256];
    private static final String PAINT_CLASS = "Landroid/graphics/Paint;";
    private static final String PROFILE_ACTIVITY_CLASS = "Lorg/telegram/ui/ProfileActivity;";
    private static final Set<String> SUB_SETTINGS_ANCHORS;
    private static final String UI_ACTION_BAR_PREFIX = "Lorg/telegram/ui/ActionBar/";
    private static final String UI_COMPONENTS_PREFIX = "Lorg/telegram/ui/Components/";
    private static final String UI_PACKAGE_PREFIX = "Lorg/telegram/ui/";
    private static final String VIEW_CLASS = "Landroid/view/View;";
    private final byte[] b;
    private final int classDefsOff;
    private final int classDefsSize;
    private final int fieldIdsOff;
    private final int methodIdsOff;
    private final int protoIdsOff;
    private final int stringIdsOff;
    private String[] strings;
    private final int typeIdsOff;

    private static boolean isInvoke(int i) {
        if (i < 110 || i > 114) {
            return i >= 116 && i <= 120;
        }
        return true;
    }

    static class Candidate {
        String budgetMethod;
        final String className;
        String paramsMethod;
        String preloadBoolField;
        final List<String> intFields = new ArrayList();
        final List<String> boolFields = new ArrayList();
        final Set<String> callerMethods = new HashSet();

        Candidate(String str) {
            this.className = str;
        }
    }

    public static final class SettingsCandidate {
        public final String bindViewMethod;
        public final List<String> bindViewParamTypes;
        public final String cellIconViewField;
        public final String factoryClassName;
        public final String factoryMethod;
        public final List<String> factoryParamTypes;
        public final String fillItemsMethod;
        public final List<String> fillItemsParamTypes;
        public final boolean fillItemsStatic;
        public final String onClickMethod;
        public final List<String> onClickParamTypes;
        public final boolean onClickStatic;
        public final String settingCellClassName;
        public final String settingsClassName;
        public final String uItemClassName;
        public final String uItemIdField;

        SettingsCandidate(String str, String str2, boolean z, List<String> list, String str3, boolean z2, List<String> list2, String str4, String str5, List<String> list3, String str6, List<String> list4, String str7, String str8, String str9, String str10) {
            this.settingsClassName = str;
            this.fillItemsMethod = str2;
            this.fillItemsStatic = z;
            this.fillItemsParamTypes = Collections.unmodifiableList(new ArrayList(list));
            this.onClickMethod = str3;
            this.onClickStatic = z2;
            this.onClickParamTypes = Collections.unmodifiableList(new ArrayList(list2));
            this.factoryClassName = str4;
            this.factoryMethod = str5;
            this.factoryParamTypes = Collections.unmodifiableList(new ArrayList(list3));
            this.bindViewMethod = str6;
            this.bindViewParamTypes = Collections.unmodifiableList(new ArrayList(list4));
            this.settingCellClassName = str7;
            this.cellIconViewField = str8;
            this.uItemClassName = str9;
            this.uItemIdField = str10;
        }

        public String binarySettingsClassName() {
            return DexScanner.toBinaryClassName(this.settingsClassName);
        }

        public String binaryFactoryClassName() {
            return DexScanner.toBinaryClassName(this.factoryClassName);
        }

        public String binarySettingCellClassName() {
            return DexScanner.toBinaryClassName(this.settingCellClassName);
        }

        public String binaryUItemClassName() {
            return DexScanner.toBinaryClassName(this.uItemClassName);
        }
    }

    static final class DownloadProgressIconCandidate {
        final String className;
        final List<String> imageReceiverFields;
        final List<String> paintFields;

        DownloadProgressIconCandidate(String str, List<String> list, List<String> list2) {
            this.className = str;
            this.paintFields = Collections.unmodifiableList(new ArrayList(list));
            this.imageReceiverFields = Collections.unmodifiableList(new ArrayList(list2));
        }

        String binaryClassName() {
            return DexScanner.toBinaryClassName(this.className);
        }
    }

    static final class SearchFieldCandidate {
        final String additionalIconsLayoutField;
        final String attachMenuItemMethod;
        final String editTextField;
        final String menuItemClassName;
        final String searchFieldClassName;
        final String updateColorsMethod;

        SearchFieldCandidate(String str, String str2, String str3, String str4, String str5, String str6) {
            this.searchFieldClassName = str;
            this.attachMenuItemMethod = str2;
            this.menuItemClassName = str3;
            this.updateColorsMethod = str4;
            this.additionalIconsLayoutField = str5;
            this.editTextField = str6;
        }

        String binarySearchFieldClassName() {
            return DexScanner.toBinaryClassName(this.searchFieldClassName);
        }

        String binaryMenuItemClassName() {
            return DexScanner.toBinaryClassName(this.menuItemClassName);
        }
    }

    static final class DownloadIconsScanResult {
        final DownloadProgressIconCandidate downloadProgressIcon;
        final SearchFieldCandidate searchField;

        DownloadIconsScanResult(DownloadProgressIconCandidate downloadProgressIconCandidate, SearchFieldCandidate searchFieldCandidate) {
            this.downloadProgressIcon = downloadProgressIconCandidate;
            this.searchField = searchFieldCandidate;
        }
    }

    private static final class FactoryBinding {
        final String bindViewMethod;
        final List<String> bindViewParamTypes;
        final String cellIconViewField;
        final String settingCellClassName;
        final String uItemIdField;

        FactoryBinding(String str, String str2, List<String> list, String str3, String str4) {
            this.uItemIdField = str;
            this.bindViewMethod = str2;
            this.bindViewParamTypes = list;
            this.settingCellClassName = str3;
            this.cellIconViewField = str4;
        }
    }

    static String toBinaryClassName(String str) {
        if (str != null && str.length() > 2 && str.charAt(0) == 'L' && str.charAt(str.length() - 1) == ';') {
            return str.substring(1, str.length() - 1).replace('/', '.');
        }
        throw new IllegalArgumentException("Invalid DEX class descriptor: " + str);
    }

    static {
        for (int i = 0; i < 256; i++) {
            OP_SIZE[i] = 1;
        }
        set(2, 2);
        set(3, 3);
        set(5, 2);
        set(6, 3);
        set(8, 2);
        set(9, 3);
        set(19, 2);
        set(21, 2);
        set(22, 2);
        set(25, 2);
        set(20, 3);
        set(23, 3);
        set(24, 5);
        set(26, 2);
        set(27, 3);
        set(28, 2);
        set(31, 2);
        set(32, 2);
        set(34, 2);
        set(35, 2);
        set(36, 3);
        set(37, 3);
        set(38, 3);
        set(41, 2);
        set(42, 3);
        set(43, 3);
        set(44, 3);
        for (int i2 = 45; i2 <= 61; i2++) {
            set(i2, 2);
        }
        for (int i3 = 68; i3 <= 81; i3++) {
            set(i3, 2);
        }
        for (int i4 = 82; i4 <= 95; i4++) {
            set(i4, 2);
        }
        for (int i5 = 96; i5 <= 109; i5++) {
            set(i5, 2);
        }
        for (int i6 = 110; i6 <= 114; i6++) {
            set(i6, 3);
        }
        for (int i7 = 116; i7 <= 120; i7++) {
            set(i7, 3);
        }
        for (int i8 = 144; i8 <= 175; i8++) {
            set(i8, 2);
        }
        for (int i9 = 208; i9 <= 226; i9++) {
            set(i9, 2);
        }
        set(250, 4);
        set(251, 4);
        set(252, 3);
        set(253, 3);
        set(254, 2);
        set(255, 2);
        SUB_SETTINGS_ANCHORS = Collections.unmodifiableSet(new HashSet(Arrays.asList("Lorg/telegram/ui/DataSettingsActivity;", "Lorg/telegram/ui/PrivacySettingsActivity;", "Lorg/telegram/ui/NotificationsSettingsActivity;", "Lorg/telegram/ui/LanguageSelectActivity;", "Lorg/telegram/ui/FiltersSetupActivity;", "Lorg/telegram/ui/SessionsActivity;")));
    }

    private static void set(int i, int i2) {
        OP_SIZE[i] = i2;
    }

    private static int u16(byte[] bArr, int i) {
        return ((bArr[i + 1] & 255) << 8) | (bArr[i] & 255);
    }

    private static int u32(byte[] bArr, int i) {
        return ((bArr[i + 3] & 255) << 24) | (bArr[i] & 255) | ((bArr[i + 1] & 255) << 8) | ((bArr[i + 2] & 255) << 16);
    }

    private static int uleb(byte[] bArr, int[] iArr) {
        int i = 0;
        int i2 = 0;
        while (true) {
            int i3 = iArr[0];
            byte b = bArr[i3];
            iArr[0] = i3 + 1;
            i |= (b & 127) << i2;
            if ((b & 128) == 0) {
                return i;
            }
            i2 += 7;
        }
    }

    private DexScanner(byte[] bArr) {
        this.b = bArr;
        this.stringIdsOff = u32(bArr, 60);
        this.typeIdsOff = u32(bArr, 68);
        this.protoIdsOff = u32(bArr, 76);
        this.fieldIdsOff = u32(bArr, 84);
        this.methodIdsOff = u32(bArr, 92);
        this.classDefsSize = u32(bArr, 96);
        this.classDefsOff = u32(bArr, 100);
    }

    private String string(int i) {
        if (i < 0) {
            return null;
        }
        if (this.strings == null) {
            this.strings = new String[u32(this.b, 56)];
        }
        String[] strArr = this.strings;
        if (i >= strArr.length) {
            return null;
        }
        String str = strArr[i];
        if (str != null) {
            return str;
        }
        int[] iArr = {u32(this.b, this.stringIdsOff + (i * 4))};
        uleb(this.b, iArr);
        int i2 = iArr[0];
        while (this.b[i2] != 0) {
            i2++;
        }
        byte[] bArr = this.b;
        int i3 = iArr[0];
        String str2 = new String(bArr, i3, i2 - i3, StandardCharsets.UTF_8);
        this.strings[i] = str2;
        return str2;
    }

    private String type(int i) {
        return string(u32(this.b, this.typeIdsOff + (i * 4)));
    }

    private String fieldOwnerName(int i) {
        return type(u16(this.b, this.fieldIdsOff + (i * 8)));
    }

    private String fieldTypeName(int i) {
        return type(u16(this.b, this.fieldIdsOff + (i * 8) + 2));
    }

    private String fieldName(int i) {
        return string(u32(this.b, this.fieldIdsOff + (i * 8) + 4));
    }

    private String methodClassName(int i) {
        return type(u16(this.b, this.methodIdsOff + (i * 8)));
    }

    private String methodName(int i) {
        return string(u32(this.b, this.methodIdsOff + (i * 8) + 4));
    }

    private int methodProtoIdx(int i) {
        return u16(this.b, this.methodIdsOff + (i * 8) + 2);
    }

    private String protoReturn(int i) {
        return type(u32(this.b, this.protoIdsOff + (i * 12) + 4));
    }

    private int protoParamCount(int i) {
        int iU32 = u32(this.b, this.protoIdsOff + (i * 12) + 8);
        if (iU32 == 0) {
            return 0;
        }
        return u32(this.b, iU32);
    }

    private List<String> protoParamTypes(int i) {
        int iU32 = u32(this.b, this.protoIdsOff + (i * 12) + 8);
        if (iU32 == 0) {
            return Collections.emptyList();
        }
        int iU33 = u32(this.b, iU32);
        if (iU33 == 0) {
            return Collections.emptyList();
        }
        ArrayList arrayList = new ArrayList(iU33);
        for (int i2 = 0; i2 < iU33; i2++) {
            arrayList.add(type(u16(this.b, iU32 + 4 + (i2 * 2))));
        }
        return arrayList;
    }

    private String dexMethodSignature(int i) {
        int iU32;
        String strMethodName = methodName(i);
        int iU33 = u32(this.b, this.protoIdsOff + (methodProtoIdx(i) * 12) + 8);
        if (iU33 != 0 && (iU32 = u32(this.b, iU33)) != 0) {
            StringBuilder sb = new StringBuilder(strMethodName.length() + 2 + (iU32 * 8));
            sb.append(strMethodName).append('(');
            for (int i2 = 0; i2 < iU32; i2++) {
                sb.append(type(u16(this.b, iU33 + 4 + (i2 * 2))));
            }
            return sb.append(')').toString();
        }
        return strMethodName + "()";
    }

    static String methodSignature(Method method) {
        Class<?>[] parameterTypes = method.getParameterTypes();
        if (parameterTypes.length == 0) {
            return method.getName() + "()";
        }
        StringBuilder sb = new StringBuilder(method.getName().length() + 2 + (parameterTypes.length * 8));
        sb.append(method.getName()).append('(');
        for (Class<?> cls : parameterTypes) {
            sb.append(typeDescriptor(cls));
        }
        return sb.append(')').toString();
    }

    private static String typeDescriptor(Class<?> cls) {
        if (cls == Integer.TYPE) {
            return "I";
        }
        if (cls == Boolean.TYPE) {
            return "Z";
        }
        if (cls == Long.TYPE) {
            return "J";
        }
        if (cls == Byte.TYPE) {
            return "B";
        }
        if (cls == Short.TYPE) {
            return "S";
        }
        if (cls == Character.TYPE) {
            return "C";
        }
        if (cls == Float.TYPE) {
            return "F";
        }
        if (cls == Double.TYPE) {
            return "D";
        }
        if (cls == Void.TYPE) {
            return "V";
        }
        String strReplace = cls.getName().replace('.', '/');
        return cls.isArray() ? strReplace : "L" + strReplace + ";";
    }

    private boolean codeInvokesGetFileCtor(int i) {
        if (i == 0) {
            return false;
        }
        int iU32 = u32(this.b, i + 12);
        int iNextInstruction = i + 16;
        int i2 = (iU32 * 2) + iNextInstruction;
        while (iNextInstruction < i2) {
            if (isInvoke(u16(this.b, iNextInstruction) & 255)) {
                int iU16 = u16(this.b, iNextInstruction + 2);
                if (GET_FILE_CLASS.equals(methodClassName(iU16)) && "<init>".equals(methodName(iU16))) {
                    return true;
                }
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return false;
    }

    private boolean codeInvokesPolicy(int i, String str, String str2, String str3) {
        if (i == 0) {
            return false;
        }
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            if (isInvoke(u16(this.b, iNextInstruction) & 255)) {
                int iU16 = u16(this.b, iNextInstruction + 2);
                String strMethodName = methodName(iU16);
                if ((str2.equals(strMethodName) || str3.equals(strMethodName)) && str.equals(methodClassName(iU16))) {
                    int iMethodProtoIdx = methodProtoIdx(iU16);
                    if ("V".equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) == 0) {
                        return true;
                    }
                }
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return false;
    }

    private Candidate scan(int i, int i2) {
        Candidate candidateTryClass;
        for (int i3 = 0; i3 < this.classDefsSize; i3++) {
            int i4 = this.classDefsOff + (i3 * 32);
            int iU32 = u32(this.b, i4 + 24);
            if (iU32 != 0 && (candidateTryClass = tryClass(u32(this.b, i4), iU32, i, i2)) != null) {
                return candidateTryClass;
            }
        }
        return null;
    }

    private Candidate tryClass(int i, int i2, int i3, int i4) {
        int[] iArr;
        int i5;
        int i6;
        int i7 = 1;
        int[] iArr2 = new int[1];
        int i8 = 0;
        iArr2[0] = i2;
        int iUleb = uleb(this.b, iArr2);
        int iUleb2 = uleb(this.b, iArr2);
        Candidate candidate = null;
        if (iUleb2 < i3 + i4 + 1) {
            return null;
        }
        int iUleb3 = uleb(this.b, iArr2);
        int iUleb4 = uleb(this.b, iArr2);
        for (int i9 = 0; i9 < iUleb; i9++) {
            uleb(this.b, iArr2);
            uleb(this.b, iArr2);
        }
        ArrayList arrayList = new ArrayList(i3);
        ArrayList arrayList2 = new ArrayList(i4);
        int i10 = 0;
        int i11 = 0;
        int i12 = 0;
        while (i10 < iUleb2) {
            int iUleb5 = uleb(this.b, iArr2);
            int i13 = i8;
            uleb(this.b, iArr2);
            i12 += iUleb5;
            String strFieldTypeName = fieldTypeName(i12);
            if ("I".equals(strFieldTypeName)) {
                arrayList.add(fieldName(i12));
            } else if ("Z".equals(strFieldTypeName)) {
                arrayList2.add(fieldName(i12));
            } else if ("Ljava/io/RandomAccessFile;".equals(strFieldTypeName)) {
                i11++;
            }
            i10++;
            i8 = i13;
        }
        int i14 = i8;
        if (i11 == 0 || arrayList.size() != i3 || arrayList2.size() != i4) {
            return null;
        }
        String strType = type(i);
        int i15 = iArr2[i14];
        String str = null;
        String str2 = null;
        int i16 = i14;
        int i17 = i16;
        int i18 = i17;
        while (true) {
            Candidate candidate2 = candidate;
            if (i16 >= 2) {
                int i19 = i15;
                int i20 = i7;
                int i21 = iUleb3;
                if (i17 == 0 || str == null || str2 == null) {
                    return candidate2;
                }
                Candidate candidate3 = new Candidate(strType);
                candidate3.intFields.addAll(arrayList);
                candidate3.boolFields.addAll(arrayList2);
                candidate3.paramsMethod = str;
                candidate3.budgetMethod = str2;
                HashSet hashSet = new HashSet();
                iArr2[i14] = i19;
                int i22 = i14;
                for (int i23 = 2; i22 < i23; i23 = 2) {
                    int i24 = i22 == 0 ? i21 : iUleb4;
                    int i25 = i14;
                    int i26 = i25;
                    while (i25 < i24) {
                        int iUleb6 = uleb(this.b, iArr2);
                        int iUleb7 = uleb(this.b, iArr2);
                        int i27 = i22;
                        int iUleb8 = uleb(this.b, iArr2);
                        i26 += iUleb6;
                        String strMethodName = methodName(i26);
                        if (strMethodName == null || strMethodName.startsWith("<") || !codeInvokesPolicy(iUleb8, strType, str, str2)) {
                            iArr = iArr2;
                        } else {
                            String strDexMethodSignature = dexMethodSignature(i26);
                            iArr = iArr2;
                            candidate3.callerMethods.add(strDexMethodSignature);
                            if ((iUleb7 & 8) == 0 && strDexMethodSignature.endsWith("(Z)")) {
                                hashSet.addAll(codeBooleanFieldsByOp(iUleb8, strType, 92));
                            }
                        }
                        i25++;
                        i22 = i27;
                        iArr2 = iArr;
                    }
                    i22++;
                }
                if (!hashSet.isEmpty()) {
                    Set<String> setCodeBooleanFieldsByOp = codeBooleanFieldsByOp(i18, strType, 85);
                    setCodeBooleanFieldsByOp.retainAll(hashSet);
                    if (setCodeBooleanFieldsByOp.size() == i20) {
                        candidate3.preloadBoolField = setCodeBooleanFieldsByOp.iterator().next();
                    }
                }
                return candidate3;
            }
            int i28 = i7;
            int i29 = i16 == 0 ? iUleb3 : iUleb4;
            int i30 = i14;
            int i31 = i30;
            while (i30 < i29) {
                int i32 = i15;
                int iUleb9 = uleb(this.b, iArr2);
                int iUleb10 = uleb(this.b, iArr2);
                int iUleb11 = uleb(this.b, iArr2);
                int i33 = i29;
                int i34 = i31 + iUleb9;
                int i35 = i16;
                String strMethodName2 = methodName(i34);
                if (strMethodName2 == null) {
                    i5 = i34;
                    i6 = iUleb3;
                } else {
                    int i36 = i17;
                    int iMethodProtoIdx = methodProtoIdx(i34);
                    i5 = i34;
                    i6 = iUleb3;
                    if ("V".equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) == 0 && !strMethodName2.startsWith("<") && (iUleb10 & 8) == 0) {
                        List<String> listCodeWrittenFields = codeWrittenFields(iUleb11, strType);
                        String[] strArr = new String[4];
                        strArr[i14] = (String) arrayList.get(15);
                        strArr[i28] = (String) arrayList.get(16);
                        strArr[2] = (String) arrayList.get(17);
                        strArr[3] = (String) arrayList.get(18);
                        if (listCodeWrittenFields.containsAll(Arrays.asList(strArr))) {
                            if (str != null) {
                                throw new IllegalStateException("Ambiguous parameter methods");
                            }
                            str = strMethodName2;
                        }
                        String[] strArr2 = new String[3];
                        strArr2[i14] = (String) arrayList2.get(15);
                        strArr2[i28] = (String) arrayList.get(9);
                        strArr2[2] = (String) arrayList.get(12);
                        if (listCodeWrittenFields.containsAll(Arrays.asList(strArr2))) {
                            if (str2 != null) {
                                throw new IllegalStateException("Ambiguous budget methods");
                            }
                            i18 = iUleb11;
                            str2 = strMethodName2;
                        }
                    }
                    i17 = (i36 == 0 && codeInvokesGetFileCtor(iUleb11)) ? i28 : i36;
                }
                i30++;
                i15 = i32;
                i16 = i35;
                i29 = i33;
                i31 = i5;
                iUleb3 = i6;
            }
            i16++;
            candidate = candidate2;
            i7 = i28;
        }
    }

    private Set<String> codeBooleanFieldsByOp(int i, String str, int i2) {
        HashSet hashSet = new HashSet();
        if (i != 0) {
            int iNextInstruction = i + 16;
            int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
            while (iNextInstruction < iU32) {
                if ((u16(this.b, iNextInstruction) & 255) == i2) {
                    int iU16 = u16(this.b, iNextInstruction + 2);
                    if (str.equals(fieldOwnerName(iU16)) && "Z".equals(fieldTypeName(iU16))) {
                        hashSet.add(fieldName(iU16));
                    }
                }
                iNextInstruction = nextInstruction(iNextInstruction);
            }
        }
        return hashSet;
    }

    private List<String> codeWrittenFields(int i, String str) {
        ArrayList arrayList = new ArrayList();
        if (i != 0) {
            int iNextInstruction = i + 16;
            int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
            while (iNextInstruction < iU32) {
                int iU16 = u16(this.b, iNextInstruction) & 255;
                if (iU16 >= 89 && iU16 <= 95) {
                    int iU17 = u16(this.b, iNextInstruction + 2);
                    if (str.equals(type(u16(this.b, this.fieldIdsOff + (iU17 * 8))))) {
                        arrayList.add(fieldName(iU17));
                    }
                }
                iNextInstruction = nextInstruction(iNextInstruction);
            }
        }
        return arrayList;
    }

    private int nextInstruction(int i) {
        int iU16 = u16(this.b, i);
        int iU17 = (iU16 == 256 || iU16 == 512 || iU16 == 768) ? u16(this.b, i + 2) : 0;
        if (iU16 == 256) {
            return i + (((iU17 * 2) + 4) * 2);
        }
        if (iU16 == 512) {
            return i + (((iU17 * 4) + 2) * 2);
        }
        if (iU16 == 768) {
            return Math.toIntExact(((long) i) + 8 + (((((long) iU17) * Integer.toUnsignedLong(u32(this.b, i + 4))) + 1) & (-2)));
        }
        return i + (OP_SIZE[iU16 & 255] * 2);
    }

    private SettingsCandidate scanSettings(ZipFile zipFile, String str) throws IOException {
        String strType;
        SettingsCandidate settingsCandidateTrySettingsClass;
        SettingsCandidate settingsCandidate = null;
        for (int i = 0; i < this.classDefsSize; i++) {
            int i2 = this.classDefsOff + (i * 32);
            int iU32 = u32(this.b, i2 + 24);
            if (iU32 != 0 && (strType = type(u32(this.b, i2))) != null && strType.startsWith(UI_PACKAGE_PREFIX) && !PROFILE_ACTIVITY_CLASS.equals(strType) && (settingsCandidateTrySettingsClass = trySettingsClass(strType, iU32, zipFile, str)) != null) {
                if (settingsCandidate != null) {
                    throw new IllegalStateException("Ambiguous SettingsActivity DEX candidates: " + settingsCandidate.settingsClassName + " vs " + settingsCandidateTrySettingsClass.settingsClassName);
                }
                settingsCandidate = settingsCandidateTrySettingsClass;
            }
        }
        return settingsCandidate;
    }

    /* JADX WARN: Code duplicated, block: B:112:0x016f A[SYNTHETIC] */
    /* JADX WARN: Code duplicated, block: B:71:0x015c  */
    /* JADX WARN: Code duplicated, block: B:73:0x0166 A[DONT_INVERT] */
    /* JADX WARN: Code duplicated, block: B:74:0x0168  */
    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Type inference failed for: r15v2, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r19v0, types: [java.util.List] */
    /* JADX WARN: Type inference failed for: r22v0, types: [io.github.catker.tgspeed.DexScanner] */
    /* JADX WARN: Type inference failed for: r2v8, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r4v14 */
    /* JADX WARN: Type inference failed for: r4v15 */
    /* JADX WARN: Type inference failed for: r4v18 */
    /* JADX WARN: Type inference failed for: r4v19 */
    /* JADX WARN: Type inference failed for: r4v20 */
    /* JADX WARN: Type inference failed for: r4v21 */
    /* JADX WARN: Type inference failed for: r4v22 */
    /* JADX WARN: Type inference failed for: r4v3, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r4v6 */
    /* JADX WARN: Type inference failed for: r4v7 */
    /* JADX WARN: Type inference failed for: r4v8 */
    /* JADX WARN: Type inference failed for: r5v3, types: [java.lang.String] */
    /* JADX WARN: Type inference failed for: r6v3, types: [java.util.List] */
    /* JADX WARN: Type inference failed for: r7v1, types: [java.util.List] */
    private SettingsCandidate trySettingsClass(String str, int i, ZipFile zipFile, String str2) throws IOException {
        int[] iArr2 = {i};
        int iUleb = uleb(this.b, iArr2);
        int iUleb2 = uleb(this.b, iArr2);
        int iUleb3 = uleb(this.b, iArr2);
        int iUleb4 = uleb(this.b, iArr2);
        for (int i4 = 0; i4 < iUleb + iUleb2; i4++) {
            uleb(this.b, iArr2);
            uleb(this.b, iArr2);
        }
        int i5 = iUleb3 + iUleb4;
        if (i5 == 0) {
            return null;
        }
        int[] iArr3 = new int[i5];
        int[] iArr4 = new int[i5];
        int[] iArr5 = new int[i5];
        int i6 = 0;
        boolean z = false;
        int i7 = 0;
        while (i6 < 2) {
            int i8 = i6 == 0 ? iUleb3 : iUleb4;
            int i9 = 0;
            int i10 = 0;
            while (i9 < i8) {
                int iUleb5 = uleb(this.b, iArr2);
                int iUleb6 = uleb(this.b, iArr2);
                int iUleb7 = uleb(this.b, iArr2);
                int i11 = i10 + iUleb5;
                iArr3[i7] = i11;
                iArr4[i7] = iUleb6;
                iArr5[i7] = iUleb7;
                i7++;
                if (i6 == 1 && !z && "createView".equals(methodName(i11))) {
                    int iMethodProtoIdx = methodProtoIdx(i11);
                    if (VIEW_CLASS.equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) == 1 && CONTEXT_CLASS.equals(protoParamTypes(iMethodProtoIdx).get(0))) {
                        z = true;
                    }
                }
                i9++;
                i10 = i11;
            }
            i6++;
        }
        if (!z) {
            return null;
        }

        String onClickMethod = null;
        boolean onClickStatic = false;
        List<String> onClickParams = null;
        String uItemClass = null;

        String fillItemsMethod = null;
        boolean fillItemsStatic = false;
        List<String> fillItemsParams = null;
        List<Integer> settingCellFactories = null;

        for (int i12 = 0; i12 < i5; i12++) {
            int codeOff = iArr5[i12];
            int methodIdx = iArr3[i12];
            if (codeOff != 0) {
                String strMethodName = methodName(methodIdx);
                if (strMethodName != null && !strMethodName.startsWith("<")) {
                    int protoIdx = methodProtoIdx(methodIdx);
                    if ("V".equals(protoReturn(protoIdx))) {
                        boolean isStatic = (iArr4[i12] & 8) != 0;
                        List<String> params = protoParamTypes(protoIdx);
                        if (!params.isEmpty()) {
                            if (isPotentialOnClickParams(str, isStatic, params)) {
                                if (codeCountSubSettingsNews(codeOff) >= 4) {
                                    if (onClickMethod != null) {
                                        throw new IllegalStateException("Ambiguous SettingsActivity onClick methods in " + str);
                                    }
                                    onClickMethod = strMethodName;
                                    onClickStatic = isStatic;
                                    onClickParams = params;
                                    uItemClass = isStatic ? params.get(1) : params.get(0);
                                }
                            }
                            if (isPotentialFillItemsParams(str, isStatic, params)) {
                                List<Integer> factories = codeFindSettingCellFactories(codeOff);
                                if (!factories.isEmpty()) {
                                    if (fillItemsMethod != null) {
                                        throw new IllegalStateException("Ambiguous SettingsActivity fillItems methods in " + str);
                                    }
                                    fillItemsMethod = strMethodName;
                                    fillItemsStatic = isStatic;
                                    fillItemsParams = params;
                                    settingCellFactories = factories;
                                }
                            }
                        }
                    }
                }
            }
        }

        if (onClickMethod == null || fillItemsMethod == null || uItemClass == null || settingCellFactories == null) {
            return null;
        }

        int selectedFactoryIdx = -1;
        int maxParamCount = 0;
        for (int factoryIdx : settingCellFactories) {
            int protoIdx = methodProtoIdx(factoryIdx);
            if (uItemClass.equals(protoReturn(protoIdx))) {
                int paramCount = protoParamCount(protoIdx);
                if (paramCount > maxParamCount) {
                    selectedFactoryIdx = factoryIdx;
                    maxParamCount = paramCount;
                }
            }
        }

        if (selectedFactoryIdx < 0) {
            return null;
        }

        String strMethodClassName = methodClassName(selectedFactoryIdx);
        String strMethodName2 = methodName(selectedFactoryIdx);
        List<String> listProtoParamTypes2 = protoParamTypes(methodProtoIdx(selectedFactoryIdx));
        FactoryBinding factoryBindingResolveFactoryBinding = resolveFactoryBinding(strMethodClassName, strMethodName2, listProtoParamTypes2, uItemClass, zipFile, str2);
        return factoryBindingResolveFactoryBinding == null ? null : new SettingsCandidate(str, fillItemsMethod, fillItemsStatic, fillItemsParams, onClickMethod, onClickStatic, onClickParams, strMethodClassName, strMethodName2, listProtoParamTypes2, factoryBindingResolveFactoryBinding.bindViewMethod, factoryBindingResolveFactoryBinding.bindViewParamTypes, factoryBindingResolveFactoryBinding.settingCellClassName, factoryBindingResolveFactoryBinding.cellIconViewField, uItemClass, factoryBindingResolveFactoryBinding.uItemIdField);
    }

    private static boolean isPotentialOnClickParams(String str, boolean z, List<String> list) {
        if (z) {
            if (list.size() < 2 || !str.equals(list.get(0))) {
                return false;
            }
            return isClassDescriptor(list.get(1));
        }
        return isClassDescriptor(list.get(0));
    }

    private static boolean isPotentialFillItemsParams(String str, boolean z, List<String> list) {
        if (z) {
            return list.size() >= 2 && str.equals(list.get(0)) && ARRAY_LIST_CLASS.equals(list.get(1));
        }
        return ARRAY_LIST_CLASS.equals(list.get(0));
    }

    private static boolean isClassDescriptor(String str) {
        return str != null && str.length() > 2 && str.charAt(0) == 'L' && str.charAt(str.length() - 1) == ';';
    }

    private static boolean isSettingCellFactoryProto(String str, List<String> list) {
        if (!isClassDescriptor(str)) {
            return false;
        }
        int size = list.size();
        if ((size == 6 || size == 7) && "I".equals(list.get(0)) && "I".equals(list.get(1)) && "I".equals(list.get(2)) && "I".equals(list.get(3)) && CHAR_SEQUENCE_CLASS.equals(list.get(4)) && CHAR_SEQUENCE_CLASS.equals(list.get(5))) {
            return size == 6 || CHAR_SEQUENCE_CLASS.equals(list.get(6));
        }
        return false;
    }

    private int codeCountSubSettingsNews(int i) {
        if (i == 0) {
            return 0;
        }
        HashSet hashSet = new HashSet();
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            if ((u16(this.b, iNextInstruction) & 255) == 34) {
                String strType = type(u16(this.b, iNextInstruction + 2));
                if (SUB_SETTINGS_ANCHORS.contains(strType)) {
                    hashSet.add(strType);
                }
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return hashSet.size();
    }

    private List<Integer> codeFindSettingCellFactories(int i) {
        if (i == 0) {
            return Collections.emptyList();
        }
        ArrayList arrayList = new ArrayList(2);
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            int iU16 = u16(this.b, iNextInstruction) & 255;
            if (iU16 == 113 || iU16 == 119) {
                int iU17 = u16(this.b, iNextInstruction + 2);
                int iMethodProtoIdx = methodProtoIdx(iU17);
                String strProtoReturn = protoReturn(iMethodProtoIdx);
                int iProtoParamCount = protoParamCount(iMethodProtoIdx);
                if ((iProtoParamCount == 6 || iProtoParamCount == 7) && isClassDescriptor(strProtoReturn) && isSettingCellFactoryProto(strProtoReturn, protoParamTypes(iMethodProtoIdx)) && !arrayList.contains(Integer.valueOf(iU17))) {
                    arrayList.add(Integer.valueOf(iU17));
                }
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return arrayList;
    }

    private FactoryBinding resolveFactoryBinding(String str, String str2, List<String> list, String str3, ZipFile zipFile, String str4) throws IOException {
        FactoryBinding factoryBindingExtractFactoryBindingInDex = extractFactoryBindingInDex(str, str2, list, str3, zipFile, str4);
        if (factoryBindingExtractFactoryBindingInDex != null) {
            return factoryBindingExtractFactoryBindingInDex;
        }
        if (zipFile == null) {
            return null;
        }
        int i = 1;
        while (true) {
            ZipEntry entry = zipFile.getEntry(i == 1 ? "classes.dex" : "classes" + i + ".dex");
            if (entry == null) {
                return null;
            }
            String str5 = str;
            FactoryBinding factoryBindingExtractFactoryBindingInDex2 = new DexScanner(readValidDex(zipFile, entry, str4)).extractFactoryBindingInDex(str5, str2, list, str3, zipFile, str4);
            if (factoryBindingExtractFactoryBindingInDex2 != null) {
                return factoryBindingExtractFactoryBindingInDex2;
            }
            i++;
            str = str5;
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    private FactoryBinding extractFactoryBindingInDex(String str, String str2, List<String> list, String str3, ZipFile zipFile, String str4) throws IOException {
        int[] iArr;
        int i;
        int i2;
        int iFindClassDataOff = findClassDataOff(str);
        FactoryBinding factoryBinding = null;
        if (iFindClassDataOff == 0) {
            return null;
        }
        int[] iArr2 = {iFindClassDataOff};
        int iUleb = uleb(this.b, iArr2);
        int iUleb2 = uleb(this.b, iArr2);
        int iUleb3 = uleb(this.b, iArr2);
        int iUleb4 = uleb(this.b, iArr2);
        for (int i3 = 0; i3 < iUleb + iUleb2; i3++) {
            uleb(this.b, iArr2);
            uleb(this.b, iArr2);
        }
        String str5 = null;
        List<String> list2 = null;
        int i4 = 0;
        int i5 = 0;
        int i6 = 0;
        int i7 = 0;
        int i8 = 0;
        while (i4 < 2) {
            int i9 = i4 == 0 ? iUleb3 : iUleb4;
            FactoryBinding factoryBinding2 = factoryBinding;
            int i10 = 0;
            int i11 = 0;
            while (i10 < i9) {
                int iUleb5 = uleb(this.b, iArr2);
                int iUleb6 = uleb(this.b, iArr2);
                int i12 = i10;
                int iUleb7 = uleb(this.b, iArr2);
                int i13 = i11 + iUleb5;
                if (iUleb7 == 0) {
                    iArr = iArr2;
                    i = i4;
                    i2 = i5;
                } else {
                    iArr = iArr2;
                    String strMethodName = methodName(i13);
                    if (strMethodName == null || strMethodName.startsWith("<")) {
                        i = i4;
                        i2 = i5;
                    } else {
                        int iMethodProtoIdx = methodProtoIdx(i13);
                        i = i4;
                        String strProtoReturn = protoReturn(iMethodProtoIdx);
                        List<String> listProtoParamTypes = protoParamTypes(iMethodProtoIdx);
                        i2 = i5;
                        boolean z = (iUleb6 & 8) != 0;
                        boolean z2 = (iUleb6 & 64) != 0;
                        if (z) {
                            if (str3.equals(strProtoReturn)) {
                                i5 = (str2.equals(strMethodName) && list.equals(listProtoParamTypes)) ? iUleb7 : i2;
                                if (listProtoParamTypes.size() == 7 && isSettingCellFactoryProto(str3, listProtoParamTypes)) {
                                    i6 = iUleb7;
                                }
                                i10 = i12 + 1;
                                iArr2 = iArr;
                                i4 = i;
                                i11 = i13;
                            }
                        } else if (!z2) {
                            if ("V".equals(strProtoReturn) && listProtoParamTypes.size() >= 2 && VIEW_CLASS.equals(listProtoParamTypes.get(0)) && str3.equals(listProtoParamTypes.get(1))) {
                                if (str5 != null) {
                                    throw new IllegalStateException("Ambiguous SettingCell$Factory bindView methods in " + str);
                                }
                                list2 = listProtoParamTypes;
                                i7 = iUleb7;
                                i5 = i2;
                                str5 = strMethodName;
                                i10 = i12 + 1;
                                iArr2 = iArr;
                                i4 = i;
                                i11 = i13;
                            } else if (i8 == 0 && VIEW_CLASS.equals(strProtoReturn) && !listProtoParamTypes.isEmpty()) {
                                if (CONTEXT_CLASS.equals(listProtoParamTypes.get(0))) {
                                    i8 = iUleb7;
                                }
                            }
                        }
                    }
                }
                i5 = i2;
                i10 = i12 + 1;
                iArr2 = iArr;
                i4 = i;
                i11 = i13;
            }
            i4++;
            factoryBinding = factoryBinding2;
            iArr2 = iArr2;
        }
        FactoryBinding factoryBinding3 = factoryBinding;
        Object objExtractParam0StoredIntField = i5 != 0 ? extractParam0StoredIntField(i5, str3) : factoryBinding3;
        if (objExtractParam0StoredIntField == null && i6 != 0 && i6 != i5) {
            objExtractParam0StoredIntField = extractParam0StoredIntField(i6, str3);
        }
        if (objExtractParam0StoredIntField == null || str5 == null || i7 == 0) {
            return factoryBinding3;
        }
        String strExtractCastViewClass = extractCastViewClass(i7);
        if (strExtractCastViewClass == null && i8 != 0) {
            strExtractCastViewClass = extractCreatedViewClass(i8);
        }
        if (strExtractCastViewClass == null) {
            return factoryBinding3;
        }
        String strExtractSetImageResourceField = extractSetImageResourceField(i7, strExtractCastViewClass);
        if (strExtractSetImageResourceField == null) {
            strExtractSetImageResourceField = resolveCellIconFieldAcrossDex(strExtractCastViewClass, zipFile, str4);
        }
        if (strExtractSetImageResourceField == null) {
            return factoryBinding3;
        }
        return new FactoryBinding((String) objExtractParam0StoredIntField, str5, list2, strExtractCastViewClass, strExtractSetImageResourceField);
    }

    private String resolveCellIconFieldAcrossDex(String str, ZipFile zipFile, String str2) throws IOException {
        String strExtractCellIconFieldInDex = extractCellIconFieldInDex(str);
        if (strExtractCellIconFieldInDex != null) {
            return strExtractCellIconFieldInDex;
        }
        if (zipFile == null) {
            return null;
        }
        int i = 1;
        while (true) {
            ZipEntry entry = zipFile.getEntry(i == 1 ? "classes.dex" : "classes" + i + ".dex");
            if (entry == null) {
                return null;
            }
            String strExtractCellIconFieldInDex2 = new DexScanner(readValidDex(zipFile, entry, str2)).extractCellIconFieldInDex(str);
            if (strExtractCellIconFieldInDex2 != null) {
                return strExtractCellIconFieldInDex2;
            }
            i++;
        }
    }

    private String extractCellIconFieldInDex(String str) {
        String strMethodName;
        String strExtractSetImageResourceField;
        int iFindClassDataOff = findClassDataOff(str);
        String str2 = null;
        if (iFindClassDataOff == 0) {
            return null;
        }
        int[] iArr = {iFindClassDataOff};
        int iUleb = uleb(this.b, iArr);
        int iUleb2 = uleb(this.b, iArr);
        int iUleb3 = uleb(this.b, iArr);
        int iUleb4 = uleb(this.b, iArr);
        for (int i = 0; i < iUleb + iUleb2; i++) {
            uleb(this.b, iArr);
            uleb(this.b, iArr);
        }
        int i2 = 0;
        while (i2 < 2) {
            int i3 = i2 == 0 ? iUleb3 : iUleb4;
            int i4 = 0;
            for (int i5 = 0; i5 < i3; i5++) {
                int iUleb5 = uleb(this.b, iArr);
                int iUleb6 = uleb(this.b, iArr);
                int iUleb7 = uleb(this.b, iArr);
                i4 += iUleb5;
                if ((iUleb6 & 8) == 0 && iUleb7 != 0 && (strMethodName = methodName(i4)) != null && !strMethodName.startsWith("<") && (strExtractSetImageResourceField = extractSetImageResourceField(iUleb7, str)) != null) {
                    if (str2 != null && !str2.equals(strExtractSetImageResourceField)) {
                        throw new IllegalStateException("Ambiguous SettingCell icon ImageView fields in " + str);
                    }
                    str2 = strExtractSetImageResourceField;
                }
            }
            i2++;
        }
        return str2;
    }

    private int findClassDataOff(String str) {
        for (int i = 0; i < this.classDefsSize; i++) {
            int i2 = this.classDefsOff + (i * 32);
            if (str.equals(type(u32(this.b, i2)))) {
                return u32(this.b, i2 + 24);
            }
        }
        return 0;
    }

    private String extractCastViewClass(int i) {
        int iU16 = u16(this.b, i);
        int iU17 = u16(this.b, i + 2);
        int i2 = (iU16 - iU17) + 1;
        if (iU17 >= 3 && i2 >= 0 && i2 < iU16) {
            boolean[] zArr = new boolean[iU16];
            zArr[i2] = true;
            int iNextInstruction = i + 16;
            int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
            while (iNextInstruction < iU32) {
                int iU18 = u16(this.b, iNextInstruction);
                int i3 = iU18 & 255;
                if (i3 == 31) {
                    int i4 = (iU18 >> 8) & 255;
                    String strType = type(u16(this.b, iNextInstruction + 2));
                    if (i4 < iU16 && zArr[i4] && isClassDescriptor(strType) && !VIEW_CLASS.equals(strType)) {
                        return strType;
                    }
                } else if (i3 == 7) {
                    int i5 = (iU18 >> 8) & 15;
                    int i6 = (iU18 >> 12) & 15;
                    if (i5 < iU16 && i6 < iU16) {
                        zArr[i5] = zArr[i6];
                    }
                } else if (i3 == 8) {
                    int i7 = (iU18 >> 8) & 255;
                    int iU19 = u16(this.b, iNextInstruction + 2);
                    if (i7 < iU16 && iU19 < iU16) {
                        zArr[i7] = zArr[iU19];
                    }
                } else if (i3 == 9) {
                    int iU110 = u16(this.b, iNextInstruction + 2);
                    int iU111 = u16(this.b, iNextInstruction + 4);
                    if (iU110 < iU16 && iU111 < iU16) {
                        zArr[iU110] = zArr[iU111];
                    }
                } else {
                    clearModifiedFlag(iU18, i3, iNextInstruction, zArr);
                }
                iNextInstruction = nextInstruction(iNextInstruction);
            }
        }
        return null;
    }

    private String extractCreatedViewClass(int i) {
        if (i == 0) {
            return null;
        }
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            if ((u16(this.b, iNextInstruction) & 255) == 34) {
                String strType = type(u16(this.b, iNextInstruction + 2));
                if (isClassDescriptor(strType) && strType.startsWith(UI_PACKAGE_PREFIX)) {
                    return strType;
                }
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return null;
    }

    private String extractSetImageResourceField(int i, String str) {
        int iU16;
        String str2;
        if (i == 0 || (iU16 = u16(this.b, i)) <= 0) {
            return null;
        }
        String[] strArr = new String[iU16];
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            int iU17 = u16(this.b, iNextInstruction);
            int i2 = iU17 & 255;
            if (i2 == 84) {
                int i3 = (iU17 >> 8) & 15;
                int iU18 = u16(this.b, iNextInstruction + 2);
                if (i3 < iU16) {
                    strArr[i3] = str.equals(fieldOwnerName(iU18)) ? fieldName(iU18) : null;
                }
            } else if (i2 == 7) {
                int i4 = (iU17 >> 8) & 15;
                int i5 = (iU17 >> 12) & 15;
                if (i4 < iU16 && i5 < iU16) {
                    strArr[i4] = strArr[i5];
                }
            } else if (i2 == 8) {
                int i6 = (iU17 >> 8) & 255;
                int iU19 = u16(this.b, iNextInstruction + 2);
                if (i6 < iU16 && iU19 < iU16) {
                    strArr[i6] = strArr[iU19];
                }
            } else if (i2 == 9) {
                int iU110 = u16(this.b, iNextInstruction + 2);
                int iU111 = u16(this.b, iNextInstruction + 4);
                if (iU110 < iU16 && iU111 < iU16) {
                    strArr[iU110] = strArr[iU111];
                }
            } else if (i2 == 31) {
                // ignore
            } else if (i2 == 110 || i2 == 116) {
                int iU112 = u16(this.b, iNextInstruction + 2);
                if ("setImageResource".equals(methodName(iU112))) {
                    int iMethodProtoIdx = methodProtoIdx(iU112);
                    if ("V".equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) == 1 && "I".equals(protoParamTypes(iMethodProtoIdx).get(0))) {
                        int i7 = i2 == 110 ? (iU17 >> 12) & 15 : (iU17 >> 8) & 255;
                        byte[] bArr = this.b;
                        int iU113 = i2 == 110 ? u16(bArr, iNextInstruction + 4) & 15 : u16(bArr, iNextInstruction + 4);
                        if (i7 >= 2 && iU113 < iU16 && (str2 = strArr[iU113]) != null) {
                            return str2;
                        }
                    }
                }
            } else {
                clearModifiedObject(iU17, i2, iNextInstruction, strArr);
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return null;
    }

    private String extractParam0StoredIntField(int i, String str) {
        int iU16 = u16(this.b, i);
        int iU17 = u16(this.b, i + 2);
        if (iU17 >= 6 && iU16 >= iU17) {
            int[] iArr = new int[iU16];
            Arrays.fill(iArr, -1);
            iArr[iU16 - iU17] = 0;
            int iNextInstruction = i + 16;
            int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
            while (iNextInstruction < iU32) {
                int iU18 = u16(this.b, iNextInstruction);
                int i2 = iU18 & 255;
                if (i2 == 89) {
                    int i3 = (iU18 >> 8) & 15;
                    int iU19 = u16(this.b, iNextInstruction + 2);
                    if (i3 < iU16 && iArr[i3] == 0 && str.equals(fieldOwnerName(iU19)) && "I".equals(fieldTypeName(iU19))) {
                        return fieldName(iU19);
                    }
                } else if (i2 == 1) {
                    int i4 = (iU18 >> 8) & 15;
                    int i5 = (iU18 >> 12) & 15;
                    if (i4 < iU16 && i5 < iU16) {
                        iArr[i4] = iArr[i5];
                    }
                } else if (i2 == 2) {
                    int i6 = (iU18 >> 8) & 255;
                    int iU110 = u16(this.b, iNextInstruction + 2);
                    if (i6 < iU16 && iU110 < iU16) {
                        iArr[i6] = iArr[iU110];
                    }
                } else if (i2 == 3) {
                    int iU111 = u16(this.b, iNextInstruction + 2);
                    int iU112 = u16(this.b, iNextInstruction + 4);
                    if (iU111 < iU16 && iU112 < iU16) {
                        iArr[iU111] = iArr[iU112];
                    }
                } else {
                    clearModifiedRegisters(iU18, i2, iNextInstruction, iArr);
                }
                iNextInstruction = nextInstruction(iNextInstruction);
            }
        }
        return null;
    }

    private void clearModifiedFlag(int i, int i2, int i3, boolean[] zArr) {
        int i4;
        int[] iArrModifiedDestination = modifiedDestination(i, i2, i3);
        int i5 = iArrModifiedDestination[0];
        if (i5 < 0 || i5 >= zArr.length) {
            return;
        }
        zArr[i5] = false;
        if (iArrModifiedDestination[1] == 0 || (i4 = i5 + 1) >= zArr.length) {
            return;
        }
        zArr[i4] = false;
    }

    private void clearModifiedObject(int i, int i2, int i3, Object[] objArr) {
        int i4;
        int[] iArrModifiedDestination = modifiedDestination(i, i2, i3);
        int i5 = iArrModifiedDestination[0];
        if (i5 < 0 || i5 >= objArr.length) {
            return;
        }
        objArr[i5] = null;
        if (iArrModifiedDestination[1] == 0 || (i4 = i5 + 1) >= objArr.length) {
            return;
        }
        objArr[i4] = null;
    }

    private void clearModifiedRegisters(int i, int i2, int i3, int[] iArr) {
        int i4;
        int[] iArrModifiedDestination = modifiedDestination(i, i2, i3);
        int i5 = iArrModifiedDestination[0];
        if (i5 < 0 || i5 >= iArr.length) {
            return;
        }
        iArr[i5] = -1;
        if (iArrModifiedDestination[1] == 0 || (i4 = i5 + 1) >= iArr.length) {
            return;
        }
        iArr[i4] = -1;
    }

    private int[] modifiedDestination(int i, int i2, int i3) {
        int iU16;
        int i4 = 1;
        if (i2 == 6) {
            iU16 = u16(this.b, i3 + 2);
        } else {
            if (i2 == 9) {
                iU16 = u16(this.b, i3 + 2);
            } else if (i2 >= 10 && i2 <= 13) {
                iU16 = (i >> 8) & 255;
                if (i2 != 11) {
                }
            } else if (i2 == 18 || i2 == 4 || i2 == 7 || i2 == 32 || i2 == 33 || ((i2 >= 82 && i2 <= 88) || ((i2 >= 123 && i2 <= 143) || (i2 >= 176 && i2 <= 215)))) {
                iU16 = (i >> 8) & 15;
                if (i2 != 4 && i2 != 83 && i2 != 125 && i2 != 126 && i2 != 128 && i2 != 129 && i2 != 131 && i2 != 133 && i2 != 134 && i2 != 136 && i2 != 139 && i2 != 140 && ((i2 < 187 || i2 > 197) && (i2 < 203 || i2 > 207))) {
                }
            } else if (i2 == 5 || i2 == 8 || ((i2 >= 19 && i2 <= 28) || i2 == 31 || i2 == 34 || i2 == 35 || ((i2 >= 68 && i2 <= 74) || ((i2 >= 96 && i2 <= 102) || ((i2 >= 144 && i2 <= 175) || (i2 >= 216 && i2 <= 226)))))) {
                int i5 = (i >> 8) & 255;
                if ((i2 < 22 || i2 > 25) && i2 != 5 && i2 != 69 && i2 != 97 && ((i2 < 155 || i2 > 165) && (i2 < 171 || i2 > 175))) {
                    i4 = 0;
                }
                iU16 = i5;
            } else {
                iU16 = -1;
            }
            i4 = 0;
        }
        return new int[]{iU16, i4};
    }

    private DownloadProgressIconCandidate scanDownloadProgressIcon() {
        int iU32;
        String strType;
        DownloadProgressIconCandidate downloadProgressIconCandidateTryDownloadProgressIconClass;
        DownloadProgressIconCandidate downloadProgressIconCandidate = null;
        for (int i = 0; i < this.classDefsSize; i++) {
            int i2 = this.classDefsOff + (i * 32);
            int iU33 = u32(this.b, i2 + 24);
            if (iU33 != 0 && (iU32 = u32(this.b, i2 + 8)) >= 0 && VIEW_CLASS.equals(type(iU32)) && (strType = type(u32(this.b, i2))) != null && strType.startsWith(UI_PACKAGE_PREFIX) && (downloadProgressIconCandidateTryDownloadProgressIconClass = tryDownloadProgressIconClass(strType, iU33)) != null) {
                if (downloadProgressIconCandidate != null) {
                    throw new IllegalStateException("Ambiguous DownloadProgressIcon DEX candidates: " + downloadProgressIconCandidate.className + " vs " + downloadProgressIconCandidateTryDownloadProgressIconClass.className);
                }
                downloadProgressIconCandidate = downloadProgressIconCandidateTryDownloadProgressIconClass;
            }
        }
        return downloadProgressIconCandidate;
    }

    private DownloadProgressIconCandidate tryDownloadProgressIconClass(String str, int i) {
        char c;
        int[] iArr = {i};
        int iUleb = uleb(this.b, iArr);
        int iUleb2 = uleb(this.b, iArr);
        DownloadProgressIconCandidate downloadProgressIconCandidate = null;
        if (iUleb2 < 4) {
            return null;
        }
        int iUleb3 = uleb(this.b, iArr);
        int iUleb4 = uleb(this.b, iArr);
        if (iUleb3 == 0 || iUleb4 < 2) {
            return null;
        }
        for (int i2 = 0; i2 < iUleb; i2++) {
            uleb(this.b, iArr);
            uleb(this.b, iArr);
        }
        ArrayList arrayList = new ArrayList(2);
        ArrayList arrayList2 = new ArrayList(2);
        int i3 = 0;
        for (int i4 = 0; i4 < iUleb2; i4++) {
            int iUleb5 = uleb(this.b, iArr);
            uleb(this.b, iArr);
            i3 += iUleb5;
            String strFieldTypeName = fieldTypeName(i3);
            if (PAINT_CLASS.equals(strFieldTypeName)) {
                arrayList.add(fieldName(i3));
            } else if (IMAGE_RECEIVER_CLASS.equals(strFieldTypeName)) {
                arrayList2.add(fieldName(i3));
            }
        }
        if (arrayList.size() != 2 || arrayList2.size() != 2) {
            return null;
        }
        int i5 = 0;
        boolean z = false;
        int i6 = 0;
        while (i5 < iUleb3) {
            int iUleb6 = uleb(this.b, iArr);
            DownloadProgressIconCandidate downloadProgressIconCandidate2 = downloadProgressIconCandidate;
            uleb(this.b, iArr);
            i6 += iUleb6;
            if (uleb(this.b, iArr) != 0 && "<init>".equals(methodName(i6))) {
                int iMethodProtoIdx = methodProtoIdx(i6);
                if ("V".equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) == 2) {
                    List<String> listProtoParamTypes = protoParamTypes(iMethodProtoIdx);
                    if (CONTEXT_CLASS.equals(listProtoParamTypes.get(0)) && "I".equals(listProtoParamTypes.get(1))) {
                        z = true;
                    }
                }
            }
            i5++;
            downloadProgressIconCandidate = downloadProgressIconCandidate2;
        }
        DownloadProgressIconCandidate downloadProgressIconCandidate3 = downloadProgressIconCandidate;
        if (!z) {
            return downloadProgressIconCandidate3;
        }
        boolean z2 = false;
        int i7 = 0;
        boolean z3 = false;
        for (int i8 = 0; i8 < iUleb4; i8++) {
            int iUleb7 = uleb(this.b, iArr);
            int iUleb8 = uleb(this.b, iArr);
            int iUleb9 = uleb(this.b, iArr);
            i7 += iUleb7;
            if ((iUleb8 & 8) != 0 || iUleb9 == 0) {
                c = 2;
            } else {
                String strMethodName = methodName(i7);
                if ("onDraw".equals(strMethodName)) {
                    int iMethodProtoIdx2 = methodProtoIdx(i7);
                    if ("V".equals(protoReturn(iMethodProtoIdx2)) && protoParamCount(iMethodProtoIdx2) == 1 && CANVAS_CLASS.equals(protoParamTypes(iMethodProtoIdx2).get(0))) {
                        z2 = true;
                    }
                } else if ("onMeasure".equals(strMethodName)) {
                    int iMethodProtoIdx3 = methodProtoIdx(i7);
                    if ("V".equals(protoReturn(iMethodProtoIdx3))) {
                        c = 2;
                        if (protoParamCount(iMethodProtoIdx3) == 2) {
                            List<String> listProtoParamTypes2 = protoParamTypes(iMethodProtoIdx3);
                            if ("I".equals(listProtoParamTypes2.get(0)) && "I".equals(listProtoParamTypes2.get(1))) {
                                z3 = true;
                            }
                        }
                    }
                }
                c = 2;
            }
        }
        return (z2 && z3) ? new DownloadProgressIconCandidate(str, arrayList, arrayList2) : downloadProgressIconCandidate3;
    }

    private SearchFieldCandidate scanFragmentSearchField() {
        int iU32;
        String strType;
        SearchFieldCandidate searchFieldCandidateTryFragmentSearchFieldClass;
        SearchFieldCandidate searchFieldCandidate = null;
        for (int i = 0; i < this.classDefsSize; i++) {
            int i2 = this.classDefsOff + (i * 32);
            int iU33 = u32(this.b, i2 + 24);
            if (iU33 != 0 && (iU32 = u32(this.b, i2 + 8)) >= 0 && FRAME_LAYOUT_CLASS.equals(type(iU32)) && (strType = type(u32(this.b, i2))) != null && strType.startsWith(UI_COMPONENTS_PREFIX) && (searchFieldCandidateTryFragmentSearchFieldClass = tryFragmentSearchFieldClass(strType, iU33)) != null) {
                if (searchFieldCandidate != null) {
                    throw new IllegalStateException("Ambiguous FragmentSearchField DEX candidates: " + searchFieldCandidate.searchFieldClassName + " vs " + searchFieldCandidateTryFragmentSearchFieldClass.searchFieldClassName);
                }
                searchFieldCandidate = searchFieldCandidateTryFragmentSearchFieldClass;
            }
        }
        return searchFieldCandidate;
    }

    private SearchFieldCandidate tryFragmentSearchFieldClass(String str, int i) {
        SearchFieldCandidate searchFieldCandidate;
        String strMethodName;
        String strExtractLinearLayoutAddViewField;
        int[] iArr = {i};
        int iUleb = uleb(this.b, iArr);
        int iUleb2 = uleb(this.b, iArr);
        SearchFieldCandidate searchFieldCandidate2 = null;
        if (iUleb2 < 3) {
            return null;
        }
        int iUleb3 = uleb(this.b, iArr);
        int iUleb4 = uleb(this.b, iArr);
        if (iUleb4 < 2) {
            return null;
        }
        for (int i2 = 0; i2 < iUleb; i2++) {
            uleb(this.b, iArr);
            uleb(this.b, iArr);
        }
        boolean z = false;
        int i3 = 0;
        boolean z2 = false;
        for (int i4 = 0; i4 < iUleb2; i4++) {
            int iUleb5 = uleb(this.b, iArr);
            uleb(this.b, iArr);
            i3 += iUleb5;
            String strFieldTypeName = fieldTypeName(i3);
            if (LINEAR_LAYOUT_CLASS.equals(strFieldTypeName)) {
                z = true;
            } else if (IMAGE_VIEW_CLASS.equals(strFieldTypeName)) {
                z2 = true;
            }
        }
        if (!z || !z2) {
            return null;
        }
        for (int i5 = 0; i5 < iUleb3; i5++) {
            uleb(this.b, iArr);
            uleb(this.b, iArr);
            uleb(this.b, iArr);
        }
        String str2 = null;
        String str3 = null;
        String str4 = null;
        int i6 = 0;
        int i7 = 0;
        int i8 = 0;
        while (i6 < iUleb4) {
            int iUleb6 = uleb(this.b, iArr);
            int iUleb7 = uleb(this.b, iArr);
            int iUleb8 = uleb(this.b, iArr);
            i8 += iUleb6;
            if ((iUleb7 & 8) != 0 || (iUleb7 & 64) != 0 || iUleb8 == 0 || (strMethodName = methodName(i8)) == null || strMethodName.startsWith("<")) {
                searchFieldCandidate = searchFieldCandidate2;
            } else {
                int iMethodProtoIdx = methodProtoIdx(i8);
                searchFieldCandidate = searchFieldCandidate2;
                if ("V".equals(protoReturn(iMethodProtoIdx))) {
                    int iProtoParamCount = protoParamCount(iMethodProtoIdx);
                    if (iProtoParamCount == 0 && "updateColors".equals(strMethodName)) {
                        i7 = iUleb8;
                    } else if (iProtoParamCount == 1) {
                        String str5 = protoParamTypes(iMethodProtoIdx).get(0);
                        if (str5 != null && str5.startsWith(UI_ACTION_BAR_PREFIX) && (strExtractLinearLayoutAddViewField = extractLinearLayoutAddViewField(iUleb8, str)) != null) {
                            if (str2 != null) {
                                throw new IllegalStateException("Ambiguous FragmentSearchField attach methods in " + str);
                            }
                            str4 = str5;
                            str2 = strMethodName;
                            str3 = strExtractLinearLayoutAddViewField;
                        }
                    }
                }
                i6++;
                searchFieldCandidate2 = searchFieldCandidate;
            }
            i6++;
            searchFieldCandidate2 = searchFieldCandidate;
        }
        return (i7 == 0 || str2 == null || str3 == null) ? searchFieldCandidate2 : new SearchFieldCandidate(str, str2, str4, "updateColors", str3, extractHintTextColorField(i7, str));
    }

    private String extractLinearLayoutAddViewField(int i, String str) {
        int iU16;
        String str2;
        if (i == 0 || (iU16 = u16(this.b, i)) <= 0) {
            return null;
        }
        String[] strArr = new String[iU16];
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            int iU17 = u16(this.b, iNextInstruction);
            int i2 = iU17 & 255;
            if (i2 == 84) {
                int i3 = (iU17 >> 8) & 15;
                int iU18 = u16(this.b, iNextInstruction + 2);
                if (i3 < iU16) {
                    strArr[i3] = (str.equals(fieldOwnerName(iU18)) && LINEAR_LAYOUT_CLASS.equals(fieldTypeName(iU18))) ? fieldName(iU18) : null;
                }
            } else if (i2 == 7) {
                int i4 = (iU17 >> 8) & 15;
                int i5 = (iU17 >> 12) & 15;
                if (i4 < iU16 && i5 < iU16) {
                    strArr[i4] = strArr[i5];
                }
            } else if (i2 == 8) {
                int i6 = (iU17 >> 8) & 255;
                int iU19 = u16(this.b, iNextInstruction + 2);
                if (i6 < iU16 && iU19 < iU16) {
                    strArr[i6] = strArr[iU19];
                }
            } else if (i2 == 9) {
                int iU110 = u16(this.b, iNextInstruction + 2);
                int iU111 = u16(this.b, iNextInstruction + 4);
                if (iU110 < iU16 && iU111 < iU16) {
                    strArr[iU110] = strArr[iU111];
                }
            } else if (i2 == 31) {
                // ignore
            } else if (i2 == 110 || i2 == 116) {
                int iU112 = u16(this.b, iNextInstruction + 2);
                if ("addView".equals(methodName(iU112))) {
                    int iMethodProtoIdx = methodProtoIdx(iU112);
                    if ("V".equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) >= 1 && VIEW_CLASS.equals(protoParamTypes(iMethodProtoIdx).get(0))) {
                        int i7 = i2 == 110 ? (iU17 >> 12) & 15 : (iU17 >> 8) & 255;
                        byte[] bArr = this.b;
                        int iU113 = i2 == 110 ? u16(bArr, iNextInstruction + 4) & 15 : u16(bArr, iNextInstruction + 4);
                        if (i7 >= 2 && iU113 < iU16 && (str2 = strArr[iU113]) != null) {
                            return str2;
                        }
                    }
                }
            } else {
                clearModifiedObject(iU17, i2, iNextInstruction, strArr);
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return null;
    }

    private String extractHintTextColorField(int i, String str) {
        int iU16;
        String str2;
        if (i == 0 || (iU16 = u16(this.b, i)) <= 0) {
            return null;
        }
        String[] strArr = new String[iU16];
        int iNextInstruction = i + 16;
        int iU32 = (u32(this.b, i + 12) * 2) + iNextInstruction;
        while (iNextInstruction < iU32) {
            int iU17 = u16(this.b, iNextInstruction);
            int i2 = iU17 & 255;
            if (i2 == 84) {
                int i3 = (iU17 >> 8) & 15;
                int iU18 = u16(this.b, iNextInstruction + 2);
                if (i3 < iU16) {
                    strArr[i3] = str.equals(fieldOwnerName(iU18)) ? fieldName(iU18) : null;
                }
            } else if (i2 == 7) {
                int i4 = (iU17 >> 8) & 15;
                int i5 = (iU17 >> 12) & 15;
                if (i4 < iU16 && i5 < iU16) {
                    strArr[i4] = strArr[i5];
                }
            } else if (i2 == 8) {
                int i6 = (iU17 >> 8) & 255;
                int iU19 = u16(this.b, iNextInstruction + 2);
                if (i6 < iU16 && iU19 < iU16) {
                    strArr[i6] = strArr[iU19];
                }
            } else if (i2 == 9) {
                int iU110 = u16(this.b, iNextInstruction + 2);
                int iU111 = u16(this.b, iNextInstruction + 4);
                if (iU110 < iU16 && iU111 < iU16) {
                    strArr[iU110] = strArr[iU111];
                }
            } else if (i2 == 31) {
                // ignore
            } else if (i2 == 110 || i2 == 116) {
                int iU112 = u16(this.b, iNextInstruction + 2);
                if ("setHintTextColor".equals(methodName(iU112))) {
                    int iMethodProtoIdx = methodProtoIdx(iU112);
                    if ("V".equals(protoReturn(iMethodProtoIdx)) && protoParamCount(iMethodProtoIdx) == 1 && "I".equals(protoParamTypes(iMethodProtoIdx).get(0))) {
                        int i7 = i2 == 110 ? (iU17 >> 12) & 15 : (iU17 >> 8) & 255;
                        byte[] bArr = this.b;
                        int iU113 = i2 == 110 ? u16(bArr, iNextInstruction + 4) & 15 : u16(bArr, iNextInstruction + 4);
                        if (i7 >= 2 && iU113 < iU16 && (str2 = strArr[iU113]) != null) {
                            return str2;
                        }
                    }
                }
            } else {
                clearModifiedObject(iU17, i2, iNextInstruction, strArr);
            }
            iNextInstruction = nextInstruction(iNextInstruction);
        }
        return null;
    }

    static Candidate findFileLoadOperation(List<String> list, int i, int i2) throws IOException {
        for (String str : list) {
            ZipFile zipFile = new ZipFile(str);
            int i3 = 1;
            while (true) {
                try {
                    ZipEntry entry = zipFile.getEntry(i3 == 1 ? "classes.dex" : "classes" + i3 + ".dex");
                    if (entry == null) {
                        break;
                    }
                    Candidate candidateScan = new DexScanner(readValidDex(zipFile, entry, str)).scan(i, i2);
                    if (candidateScan != null) {
                        zipFile.close();
                        return candidateScan;
                    }
                    i3++;
                } catch (Throwable th) {
                    try {
                        zipFile.close();
                    } catch (Throwable th2) {
                        th.addSuppressed(th2);
                    }
                    throw th;
                }
            }
            zipFile.close();
        }
        return null;
    }

    public static SettingsCandidate findSettingsScreen(List<Path> list) throws IOException {
        if (list == null || list.isEmpty()) {
            return null;
        }
        ArrayList arrayList = new ArrayList(list.size());
        for (Path path : list) {
            if (path != null) {
                arrayList.add(path.toString());
            }
        }
        return findSettingsScreenStrings(arrayList);
    }

    static SettingsCandidate findSettingsScreenStrings(List<String> list) throws IOException {
        if (list != null && !list.isEmpty()) {
            for (String str : list) {
                if (str != null && !str.isEmpty()) {
                    ZipFile zipFile = new ZipFile(str);
                    int i = 1;
                    while (true) {
                        try {
                            ZipEntry entry = zipFile.getEntry(i == 1 ? "classes.dex" : "classes" + i + ".dex");
                            if (entry != null) {
                                SettingsCandidate settingsCandidateScanSettings = new DexScanner(readValidDex(zipFile, entry, str)).scanSettings(zipFile, str);
                                if (settingsCandidateScanSettings != null) {
                                    zipFile.close();
                                    return settingsCandidateScanSettings;
                                }
                                i++;
                            } else {
                                zipFile.close();
                                break;
                            }
                        } catch (Throwable th) {
                            try {
                                zipFile.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                            throw th;
                        }
                    }
                }
            }
        }
        return null;
    }

    static DownloadProgressIconCandidate findDownloadProgressIcon(List<Path> list) throws IOException {
        DownloadIconsScanResult downloadIconsScanResultFindDownloadIcons = findDownloadIcons(list);
        if (downloadIconsScanResultFindDownloadIcons != null) {
            return downloadIconsScanResultFindDownloadIcons.downloadProgressIcon;
        }
        return null;
    }

    static SearchFieldCandidate findFragmentSearchField(List<Path> list) throws IOException {
        DownloadIconsScanResult downloadIconsScanResultFindDownloadIcons = findDownloadIcons(list);
        if (downloadIconsScanResultFindDownloadIcons != null) {
            return downloadIconsScanResultFindDownloadIcons.searchField;
        }
        return null;
    }

    static DownloadIconsScanResult findDownloadIcons(List<Path> list) throws IOException {
        if (list == null || list.isEmpty()) {
            return null;
        }
        ArrayList arrayList = new ArrayList(list.size());
        for (Path path : list) {
            if (path != null) {
                arrayList.add(path.toString());
            }
        }
        return findDownloadIconsStrings(arrayList);
    }

    static DownloadIconsScanResult findDownloadIconsStrings(List<String> list) throws IOException {
        if (list != null && !list.isEmpty()) {
            boolean z = false;
            DownloadProgressIconCandidate downloadProgressIconCandidate = null;
            SearchFieldCandidate searchFieldCandidate = null;
            for (String str : list) {
                if (str != null && !str.isEmpty()) {
                    ZipFile zipFile = new ZipFile(str);
                    int i = 1;
                    while (true) {
                        try {
                            ZipEntry entry = zipFile.getEntry(i == 1 ? "classes.dex" : "classes" + i + ".dex");
                            if (entry != null) {
                                DexScanner dexScanner = new DexScanner(readValidDex(zipFile, entry, str));
                                DownloadProgressIconCandidate downloadProgressIconCandidateScanDownloadProgressIcon = dexScanner.scanDownloadProgressIcon();
                                if (downloadProgressIconCandidateScanDownloadProgressIcon != null) {
                                    if (downloadProgressIconCandidate != null) {
                                        throw new IllegalStateException("Ambiguous DownloadProgressIcon DEX candidates: " + downloadProgressIconCandidate.className + " vs " + downloadProgressIconCandidateScanDownloadProgressIcon.className);
                                    }
                                    downloadProgressIconCandidate = downloadProgressIconCandidateScanDownloadProgressIcon;
                                }
                                SearchFieldCandidate searchFieldCandidateScanFragmentSearchField = dexScanner.scanFragmentSearchField();
                                if (searchFieldCandidateScanFragmentSearchField != null) {
                                    if (searchFieldCandidate != null) {
                                        throw new IllegalStateException("Ambiguous FragmentSearchField DEX candidates: " + searchFieldCandidate.searchFieldClassName + " vs " + searchFieldCandidateScanFragmentSearchField.searchFieldClassName);
                                    }
                                    searchFieldCandidate = searchFieldCandidateScanFragmentSearchField;
                                }
                                i++;
                            } else {
                                zipFile.close();
                                z = true;
                                break;
                            }
                        } catch (Throwable th) {
                            try {
                                zipFile.close();
                            } catch (Throwable th2) {
                                th.addSuppressed(th2);
                            }
                            throw th;
                        }
                    }
                }
            }
            if (z && (downloadProgressIconCandidate != null || searchFieldCandidate != null)) {
                return new DownloadIconsScanResult(downloadProgressIconCandidate, searchFieldCandidate);
            }
        }
        return null;
    }

    private static byte[] readValidDex(ZipFile zipFile, ZipEntry zipEntry, String str) throws IOException {
        byte[] bArr = read(zipFile, zipEntry);
        if (bArr.length >= 112 && bArr[0] == 100 && bArr[1] == 101 && bArr[2] == 120) {
            return bArr;
        }
        throw new IOException("Invalid DEX: " + str + "!/" + zipEntry.getName());
    }

    private static byte[] read(ZipFile zipFile, ZipEntry zipEntry) throws IOException {
        long size = zipEntry.getSize();
        if (size > 2147483647L) {
            throw new IOException("DEX entry too large: " + zipEntry.getName());
        }
        InputStream inputStream = zipFile.getInputStream(zipEntry);
        int i = 0;
        try {
            if (size >= 0) {
                int i2 = (int) size;
                byte[] bArr = new byte[i2];
                while (i < i2) {
                    int i3 = inputStream.read(bArr, i, i2 - i);
                    if (i3 < 0) {
                        throw new IOException("Truncated DEX entry: " + zipEntry.getName());
                    }
                    i += i3;
                }
                if (inputStream != null) {
                    inputStream.close();
                }
                return bArr;
            }
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(65536);
            byte[] bArr2 = new byte[65536];
            while (true) {
                int i4 = inputStream.read(bArr2);
                if (i4 == -1) {
                    break;
                }
                byteArrayOutputStream.write(bArr2, 0, i4);
            }
            byte[] byteArray = byteArrayOutputStream.toByteArray();
            if (inputStream != null) {
                inputStream.close();
            }
            return byteArray;
        } catch (Throwable th) {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable th2) {
                    th.addSuppressed(th2);
                }
            }
            throw th;
        }
    }
}
