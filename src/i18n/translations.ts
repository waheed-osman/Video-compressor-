import { ActionType, FileCategory, Language } from '../types/organizer';

export const UI_COPY: Record<
  Language,
  {
    brand: string;
    nav: {
      scan: string;
      categories: string;
      duplicates: string;
      quality: string;
      compress: string;
      lock: string;
      queue: string;
      desktop: string;
    };
    controls: {
      language: string;
      darkMode: string;
      lightMode: string;
      dryRunLabel: string;
      dryRunOn: string;
      dryRunOff: string;
      startScan: string;
      pauseScan: string;
      resumeScan: string;
      cancelScan: string;
      pickLocalFolder: string;
      resetWorkspace: string;
      buildActionPlan: string;
      approveSelected: string;
      approveAll: string;
      rejectSelected: string;
      uncheckAll: string;
      executeApproved: string;
      simulateDryRun: string;
      downloadDesktopZip: string;
      runUnitTests: string;
    };
    scan: {
      title: string;
      subtitle: string;
      drivesHeader: string;
      exclusionsHeader: string;
      addExclusionPlaceholder: string;
      addButton: string;
      destinationHeader: string;
      destinationRootLabel: string;
      structureLabel: string;
      structureCategory: string;
      structureCategoryExt: string;
      structureCategoryDate: string;
      keepRuleLabel: string;
      preferredPathLabel: string;
      progressScanned: string;
      progressSkipped: string;
      progressElapsed: string;
      progressEta: string;
      progressCurrent: string;
      localFolderHint: string;
    };
    categories: {
      title: string;
      subtitle: string;
      searchPlaceholder: string;
      all: string;
      colName: string;
      colCategory: string;
      colSize: string;
      colSourcePath: string;
      colTargetPreview: string;
    };
    duplicates: {
      title: string;
      subtitle: string;
      stage1: string;
      stage2: string;
      groupsFound: string;
      reclaimableSpace: string;
      keepRuleSelector: string;
      masterCopy: string;
      duplicateCandidate: string;
      makeMaster: string;
      noDuplicates: string;
    };
    quality: {
      title: string;
      subtitle: string;
      minWidth: string;
      minHeight: string;
      minSharpness: string;
      minSizeKb: string;
      reanalyze: string;
      flaggedCount: string;
      passedCount: string;
      sharpnessScore: string;
      dimensions: string;
      fileSize: string;
      aspectRatio: string;
      sideBySideTitle: string;
      flaggedPreview: string;
      referencePreview: string;
      verdictFlagged: string;
      verdictHealthy: string;
      selectPrompt: string;
    };
    queue: {
      title: string;
      subtitle: string;
      zeroUnapprovedBanner: string;
      deletionTargetLabel: string;
      recycleBinDefault: string;
      permanentDelete: string;
      permanentWarning: string;
      colApprove: string;
      colAction: string;
      colSource: string;
      colTarget: string;
      colSize: string;
      colReason: string;
      modalTitle: string;
      modalDryRunNote: string;
      modalLiveNote: string;
      modalConfirmBtn: string;
      modalCancelBtn: string;
      logTitle: string;
      undoBtn: string;
      rolledBackLabel: string;
      emptyQueue: string;
      emptyLogs: string;
    };
    desktop: {
      title: string;
      subtitle: string;
      stackTitle: string;
      setupTitle: string;
      testsTitle: string;
      codeBrowserTitle: string;
      copyFile: string;
      copied: string;
    };
    categoryNames: Record<FileCategory, string>;
    actionNames: Record<ActionType, string>;
    keepRules: {
      oldest: string;
      newest: string;
      preferred_path: string;
      shortest_path: string;
    };
  }
> = {
  en: {
    brand: 'Masar Organizer',
    nav: {
      scan: 'Scan & Drives',
      categories: 'Classification',
      duplicates: 'Duplicates',
      quality: 'Image Quality',
      compress: 'Video Compressor',
      lock: 'App Lock & Vault',
      queue: 'Approval & Log',
      desktop: 'Android APK & Desktop',
    },
    controls: {
      language: 'العربية',
      darkMode: 'Dark Mode',
      lightMode: 'Light Mode',
      dryRunLabel: 'Dry-Run Safe Simulation',
      dryRunOn: 'Simulation ON',
      dryRunOff: 'Live Execution',
      startScan: 'Start Multi-Drive Scan',
      pauseScan: 'Pause',
      resumeScan: 'Resume',
      cancelScan: 'Cancel',
      pickLocalFolder: 'Scan Real Local Folder',
      resetWorkspace: 'Reset Sample Drives',
      buildActionPlan: 'Generate Action Plan',
      approveSelected: 'Approve Selected',
      approveAll: 'Approve All',
      rejectSelected: 'Reject Selected',
      uncheckAll: 'Clear Approvals',
      executeApproved: 'Execute Approved Actions',
      simulateDryRun: 'Run Dry-Run Simulation',
      downloadDesktopZip: 'Download Windows Desktop Project (.zip)',
      runUnitTests: 'Run Browser Verification Tests',
    },
    scan: {
      title: 'System & Multi-Drive Discovery',
      subtitle: 'Select Windows drives or a local folder, configure exclusion guards, and run a non-blocking scan.',
      drivesHeader: 'Target Drives & Sources',
      exclusionsHeader: 'Protected Exclusion List',
      addExclusionPlaceholder: 'Add folder name or path (e.g. node_modules)',
      addButton: 'Add',
      destinationHeader: 'Organization & Classification Rules',
      destinationRootLabel: 'Destination Root Path',
      structureLabel: 'Folder Structure Template',
      structureCategory: 'Destination / Category',
      structureCategoryExt: 'Destination / Category / Extension',
      structureCategoryDate: 'Destination / Category / YYYY-MM',
      keepRuleLabel: 'Default Duplicate Keep Rule',
      preferredPathLabel: 'Preferred Keep Path Prefix',
      progressScanned: 'Files Scanned',
      progressSkipped: 'Excluded Skipped',
      progressElapsed: 'Elapsed',
      progressEta: 'Est. Remaining',
      progressCurrent: 'Current Path',
      localFolderHint: 'Chromium/Edge users can pick a real folder on Windows for live SHA-256 and Canvas Laplacian analysis.',
    },
    categories: {
      title: 'Smart File Classification',
      subtitle: 'Automatic grouping by file extension with live destination path preview.',
      searchPlaceholder: 'Search filename or path...',
      all: 'All Categories',
      colName: 'File Name',
      colCategory: 'Category',
      colSize: 'Size',
      colSourcePath: 'Current Source Path',
      colTargetPreview: 'Planned Target Path',
    },
    duplicates: {
      title: 'Two-Stage SHA-256 Duplicate Detection',
      subtitle: 'Stage 1 groups exact byte sizes; Stage 2 verifies partial and full SHA-256 content hashes.',
      stage1: 'Stage 1 · Exact Byte Size Match',
      stage2: 'Stage 2 · Partial + Full SHA-256 Verification',
      groupsFound: 'Duplicate Groups',
      reclaimableSpace: 'Reclaimable Space',
      keepRuleSelector: 'Keep Rule',
      masterCopy: 'Keep (Master)',
      duplicateCandidate: 'Candidate for Recycle Bin',
      makeMaster: 'Keep This Copy',
      noDuplicates: 'No exact content duplicates found in the current scan.',
    },
    quality: {
      title: 'Low-Quality & Blurry Image Inspector',
      subtitle: 'Analyzes pixel-level Laplacian variance, resolution bounds, and tiny compressed thumbnails.',
      minWidth: 'Min Width (px)',
      minHeight: 'Min Height (px)',
      minSharpness: 'Min Sharpness (Laplacian)',
      minSizeKb: 'Min File Size (KB)',
      reanalyze: 'Recalculate Quality',
      flaggedCount: 'Flagged Images',
      passedCount: 'Healthy Images',
      sharpnessScore: 'Laplacian Score',
      dimensions: 'Dimensions',
      fileSize: 'File Size',
      aspectRatio: 'Aspect Ratio',
      sideBySideTitle: 'Side-by-Side Visual Inspector',
      flaggedPreview: 'Selected Image Under Review',
      referencePreview: 'Sharp Reference Comparison',
      verdictFlagged: 'Flagged Low-Quality',
      verdictHealthy: 'Sharp & High-Res',
      selectPrompt: 'Select any image row to inspect sharpness and dimensions.',
    },
    queue: {
      title: 'Approval Queue & Rollback Log',
      subtitle: 'Zero unapproved actions: every move, cross-drive copy, or Recycle Bin deletion requires explicit approval.',
      zeroUnapprovedBanner: 'Safety Gate Active — Files are never moved or deleted without checked approval and final confirmation.',
      deletionTargetLabel: 'Deletion Target',
      recycleBinDefault: 'Windows Recycle Bin (Default)',
      permanentDelete: 'Permanent Delete',
      permanentWarning: 'I understand permanent deletion bypasses the Windows Recycle Bin.',
      colApprove: 'Approve',
      colAction: 'Action Type',
      colSource: 'Source Path',
      colTarget: 'Target / Destination',
      colSize: 'Size',
      colReason: 'Reason / Hash / Score',
      modalTitle: 'Final Confirmation Summary',
      modalDryRunNote: 'Dry-Run Simulation is enabled. Zero files on disk will be modified; a simulation report will be logged.',
      modalLiveNote: 'Live Execution is enabled. Approved files will be organized or sent to the selected deletion target.',
      modalConfirmBtn: 'Confirm & Proceed',
      modalCancelBtn: 'Cancel',
      logTitle: 'Operation & Undo Rollback Log',
      undoBtn: 'Undo Move',
      rolledBackLabel: 'Rolled Back',
      emptyQueue: 'No pending actions. Generate an action plan from the Scan tab or after reviewing files.',
      emptyLogs: 'No operations simulated or executed yet.',
    },
    desktop: {
      title: 'Windows Desktop Edition & Automated Tests',
      subtitle: 'Complete Python + PySide6 + OpenCV + send2trash Windows desktop codebase ready to run or package as .exe.',
      stackTitle: 'Recommended Windows Desktop Stack',
      setupTitle: 'Windows Setup & Build Commands',
      testsTitle: 'Engine Verification Suite',
      codeBrowserTitle: 'Desktop Source Files (/desktop-app)',
      copyFile: 'Copy Code',
      copied: 'Copied',
    },
    categoryNames: {
      Videos: 'Videos',
      Audio: 'Audio',
      Images: 'Images',
      Documents: 'Documents',
      'Archives & Executables': 'Archives & Executables',
      Others: 'Others',
    },
    actionNames: {
      Move: 'Move',
      'Copy & Verify': 'Copy & Verify',
      'Delete Duplicate': 'Delete Duplicate',
      'Delete Low-Quality Image': 'Delete Low-Quality Image',
    },
    keepRules: {
      oldest: 'Keep Oldest Modified',
      newest: 'Keep Newest Modified',
      preferred_path: 'Keep Preferred Folder/Drive',
      shortest_path: 'Keep Shortest Path',
    },
  },
  ar: {
    brand: 'مسار لتنظيم الملفات',
    nav: {
      scan: 'الفحص والأقراص',
      categories: 'التصنيف الذكي',
      duplicates: 'الملفات المكررة',
      quality: 'جودة الصور',
      compress: 'ضغط الفيديو',
      lock: 'القفل والخزنة',
      queue: 'الموافقة والسجل',
      desktop: 'حزمة APK وسطح المكتب',
    },
    controls: {
      language: 'English',
      darkMode: 'الوضع الداكن',
      lightMode: 'الوضع الفاتح',
      dryRunLabel: 'وضع المحاكاة الآمنة (Dry-Run)',
      dryRunOn: 'المحاكاة مفعّلة',
      dryRunOff: 'تنفيذ فعلي',
      startScan: 'بدء فحص الأقراص',
      pauseScan: 'إيقاف مؤقت',
      resumeScan: 'استئناف',
      cancelScan: 'إلغاء',
      pickLocalFolder: 'فحص مجلد حقيقي من الجهاز',
      resetWorkspace: 'إعادة ضبط الأقراص التجريبية',
      buildActionPlan: 'إنشاء خطة العمل',
      approveSelected: 'اعتماد المحدد',
      approveAll: 'اعتماد الكل',
      rejectSelected: 'رفض المحدد',
      uncheckAll: 'إلغاء الاعتماد',
      executeApproved: 'تنفيذ العمليات المعتمدة',
      simulateDryRun: 'تشغيل المحاكاة الآمنة',
      downloadDesktopZip: 'تحميل مشروع سطح المكتب لويندوز (.zip)',
      runUnitTests: 'تشغيل اختبارات التحقق',
    },
    scan: {
      title: 'الاكتشاف الذكي للأقراص والمجلدات',
      subtitle: 'اختر أقراص ويندوز أو مجلداً محلياً، واضبط قائمة الاستثناءات لحماية ملفات النظام، ثم ابدأ الفحص المتعدد.',
      drivesHeader: 'الأقراص ومصادر الفحص',
      exclusionsHeader: 'قائمة الاستثناءات المحمية',
      addExclusionPlaceholder: 'أضف اسم مجلد أو مسار للاستثناء (مثل node_modules)',
      addButton: 'إضافة',
      destinationHeader: 'إعدادات التنظيم والوجهة',
      destinationRootLabel: 'المجلد الوجهة الرئيسي',
      structureLabel: 'هيكل المجلدات المقترح',
      structureCategory: 'الوجهة / التصنيف',
      structureCategoryExt: 'الوجهة / التصنيف / الامتداد',
      structureCategoryDate: 'الوجهة / التصنيف / السنة-الشهر',
      keepRuleLabel: 'قاعدة الاحتفاظ بالنسخة الأصلية',
      preferredPathLabel: 'بادئة المسار المفضّل للاحتفاظ',
      progressScanned: 'الملفات المفحوصة',
      progressSkipped: 'المستثناة',
      progressElapsed: 'الوقت المنقضي',
      progressEta: 'الوقت المتبقي المتوقع',
      progressCurrent: 'المسار الحالي',
      localFolderHint: 'يمكن لمستخدمي Chrome أو Edge اختيار مجلد فعلي على ويندوز لحساب SHA-256 وفحص حدة الصور مباشرة.',
    },
    categories: {
      title: 'التصنيف التلقائي حسب النوع',
      subtitle: 'فرز تلقائي للفيديوهات والصوتيات والصور والمستندات والأرشيفات مع معاينة المسار الهدف.',
      searchPlaceholder: 'ابحث باسم الملف أو المسار...',
      all: 'جميع التصنيفات',
      colName: 'اسم الملف',
      colCategory: 'التصنيف',
      colSize: 'الحجم',
      colSourcePath: 'المسار الحالي',
      colTargetPreview: 'المسار المقترح',
    },
    duplicates: {
      title: 'كشف التكرار الدقيق عبر SHA-256',
      subtitle: 'المرحلة الأولى تطابق الحجم بالبايت، والمرحلة الثانية تتحقق من البصمة الجزئية والكاملة للمحتوى.',
      stage1: 'المرحلة 1 · مطابقة الحجم الدقيق بالبايت',
      stage2: 'المرحلة 2 · التحقق ببصمة SHA-256 الكاملة',
      groupsFound: 'مجموعات التكرار',
      reclaimableSpace: 'المساحة القابلة للاسترداد',
      keepRuleSelector: 'قاعدة الاحتفاظ',
      masterCopy: 'النسخة المحفوظة',
      duplicateCandidate: 'مرشح لسلة المحذوفات',
      makeMaster: 'اجعل هذه النسخة أصلية',
      noDuplicates: 'لا توجد ملفات مكررة مطابقة للمحتوى في الفحص الحالي.',
    },
    quality: {
      title: 'فاحص الصور الضبابية ومنخفضة الجودة',
      subtitle: 'يحسب حدة الحواف بتباين لابلاس (Laplacian Variance) وأبعاد الدقة وحجم الضغط.',
      minWidth: 'أقل عرض (بكسل)',
      minHeight: 'أقل ارتفاع (بكسل)',
      minSharpness: 'أقل درجة حدة (Laplacian)',
      minSizeKb: 'أقل حجم ملف (ك.ب)',
      reanalyze: 'إعادة تحليل الجودة',
      flaggedCount: 'صور منخفضة الجودة',
      passedCount: 'صور سليمة وعالية الدقة',
      sharpnessScore: 'درجة الحدة',
      dimensions: 'الأبعاد',
      fileSize: 'حجم الملف',
      aspectRatio: 'نسبة العرض للارتفاع',
      sideBySideTitle: 'المعاينة المقارنة جنباً إلى جنب',
      flaggedPreview: 'الصورة المحددة للفحص',
      referencePreview: 'مرجع عالي الحدة للمقارنة',
      verdictFlagged: 'جودة منخفضة / ضبابية',
      verdictHealthy: 'واضحة وعالية الدقة',
      selectPrompt: 'اختر أي صورة من القائمة لمعاينة الحدة والأبعاد.',
    },
    queue: {
      title: 'قائمة الموافقة الصارمة وسجل التراجع',
      subtitle: 'بوابة أمان تمنع أي نقل أو حذف تلقائي دون موافقة صريحة وتأكيد نهائي.',
      zeroUnapprovedBanner: 'بوابة الأمان نشطة — لن يتم نقل أو حذف أي ملف دون تفعيل الموافقة والتأكيد النهائي.',
      deletionTargetLabel: 'وجهة الحذف',
      recycleBinDefault: 'سلة محذوفات ويندوز (افتراضي)',
      permanentDelete: 'حذف نهائي دائم',
      permanentWarning: 'أؤكد أن الحذف النهائي يتجاوز سلة المحذوفات ولا يمكن التراجع عنه.',
      colApprove: 'اعتماد',
      colAction: 'نوع العملية',
      colSource: 'المسار المصدر',
      colTarget: 'المسار الهدف / الوجهة',
      colSize: 'الحجم',
      colReason: 'السبب / البصمة / التقييم',
      modalTitle: 'ملخص التأكيد النهائي قبل التنفيذ',
      modalDryRunNote: 'وضع المحاكاة الآمنة مفعّل: لن يتغير أي ملف على القرص، وسيتم تسجيل تقرير المحاكاة فقط.',
      modalLiveNote: 'التنفيذ الفعلي مفعّل: سيتم نقل الملفات المعتمدة أو إرسالها إلى وجهة الحذف المحددة.',
      modalConfirmBtn: 'تأكيد ومتابعة',
      modalCancelBtn: 'إلغاء',
      logTitle: 'سجل العمليات والتراجع (Undo / Rollback)',
      undoBtn: 'تراجع عن النقل',
      rolledBackLabel: 'تم التراجع',
      emptyQueue: 'لا توجد عمليات معلقة حالياً. أنشئ خطة العمل بعد الفحص.',
      emptyLogs: 'لم يتم تنفيذ أو محاكاة أي عمليات بعد.',
    },
    desktop: {
      title: 'تطبيق سطح المكتب لويندوز والاختبارات البرمجية',
      subtitle: 'مشروع Python + PySide6 + OpenCV + send2trash كامل وجاهز للتشغيل أو التحويل لملف .exe.',
      stackTitle: 'الحزمة المقترحة لتطبيق ويندوز',
      setupTitle: 'أوامر التثبيت والتشغيل على ويندوز',
      testsTitle: 'حزمة اختبارات التحقق البرمجية',
      codeBrowserTitle: 'ملفات مشروع سطح المكتب (/desktop-app)',
      copyFile: 'نسخ الكود',
      copied: 'تم النسخ',
    },
    categoryNames: {
      Videos: 'فيديوهات',
      Audio: 'صوتيات',
      Images: 'صور',
      Documents: 'مستندات',
      'Archives & Executables': 'أرشيفات وتنفيذيات',
      Others: 'ملفات أخرى',
    },
    actionNames: {
      Move: 'نقل',
      'Copy & Verify': 'نسخ وتحقق SHA-256',
      'Delete Duplicate': 'حذف مكرر',
      'Delete Low-Quality Image': 'حذف صورة منخفضة الجودة',
    },
    keepRules: {
      oldest: 'الاحتفاظ بالأقدم تعديلاً',
      newest: 'الاحتفاظ بالأحدث تعديلاً',
      preferred_path: 'الاحتفاظ بالمجلد/القرص المفضّل',
      shortest_path: 'الاحتفاظ بأقصر مسار',
    },
  },
};
