import { DriveVolume, ScannedFile } from '../types/organizer';
import { classifyExtension } from '../engine/classifier';

const IMG_MOUNTAIN = '/src/assets/images/sample_landscape_mountain_1797372137731.jpg';
const IMG_CAMERA = '/src/assets/images/sample_studio_camera_1797372138162.jpg';
const IMG_ATRIUM = '/src/assets/images/sample_city_architecture_1797372137834.jpg';
const IMG_BLUEPRINT = '/src/assets/images/sample_document_receipt_1797372137241.jpg';

export const DEFAULT_EXCLUSIONS: string[] = [
  'Windows',
  'Program Files',
  'Program Files (x86)',
  'AppData',
  '$RECYCLE.BIN',
  'System Volume Information',
];

export const INITIAL_DRIVES: DriveVolume[] = [
  {
    id: 'drive-c',
    label: 'System (C:)',
    rootPath: 'C:\\',
    totalBytes: 512 * 1024 ** 3,
    usedBytes: 318 * 1024 ** 3,
    fileSystem: 'NTFS',
    selected: true,
  },
  {
    id: 'drive-d',
    label: 'Projects (D:)',
    rootPath: 'D:\\',
    totalBytes: 1000 * 1024 ** 3,
    usedBytes: 612 * 1024 ** 3,
    fileSystem: 'NTFS',
    selected: true,
  },
  {
    id: 'drive-g',
    label: 'Media_Capture (G:)',
    rootPath: 'G:\\',
    totalBytes: 2000 * 1024 ** 3,
    usedBytes: 1420 * 1024 ** 3,
    fileSystem: 'NTFS',
    selected: true,
  },
  {
    id: 'drive-h',
    label: 'Archive_Vault (H:)',
    rootPath: 'H:\\',
    totalBytes: 4000 * 1024 ** 3,
    usedBytes: 1890 * 1024 ** 3,
    fileSystem: 'exFAT',
    selected: true,
  },
];

function makeVirtualFile(
  id: string,
  path: string,
  sizeBytes: number,
  modifiedIso: string,
  contentSeed?: string,
  imageProfile?: ScannedFile['imageProfile'],
): ScannedFile {
  const parts = path.split('\\');
  const name = parts[parts.length - 1];
  const dotIdx = name.lastIndexOf('.');
  const extension = dotIdx >= 0 ? name.slice(dotIdx).toLowerCase() : '';
  const drive = `${path.slice(0, 2)}\\`;
  const ts = new Date(modifiedIso).getTime();

  return {
    id,
    name,
    extension,
    path,
    drive,
    sizeBytes,
    modifiedAt: ts,
    createdAt: ts - 86_400_000,
    category: classifyExtension(extension),
    contentSeed: contentSeed ?? `${id}-${name}-${sizeBytes}`,
    imageProfile,
    previewUrl: imageProfile?.sourceImageUrl,
  };
}

export function createVirtualDriveSnapshot(): ScannedFile[] {
  return [
    // System / Excluded files (used to demonstrate genuine exclusion skipping during scan)
    makeVirtualFile('sys-1', 'C:\\Windows\\System32\\ntoskrnl.exe', 10_485_760, '2026-01-12T08:00:00Z'),
    makeVirtualFile('sys-2', 'C:\\Program Files\\Adobe\\Premiere.exe', 48_234_496, '2026-03-04T11:20:00Z'),
    makeVirtualFile('sys-3', 'C:\\Program Files (x86)\\Common Files\\updater.msi', 14_120_000, '2026-02-18T09:10:00Z'),
    makeVirtualFile('sys-4', 'C:\\Users\\Waheed\\AppData\\Local\\Temp\\cache_912.tmp', 5_242_880, '2026-11-29T17:45:00Z'),
    makeVirtualFile('sys-5', 'G:\\$RECYCLE.BIN\\deleted_clip_old.mp4', 84_000_000, '2025-12-01T14:00:00Z'),

    // Videos across C:, G:, H: (with exact cross-drive duplicate under different name)
    makeVirtualFile('vid-1', 'G:\\Raw_Footage\\Alpine_Drone_4K.mp4', 412_876_800, '2026-06-14T10:15:00Z', 'ALPINE_4K_STREAM_V1'),
    makeVirtualFile('vid-2', 'H:\\Incoming_Backups\\Camera_Dump\\MOV_0882_copy.mp4', 412_876_800, '2026-09-21T16:40:00Z', 'ALPINE_4K_STREAM_V1'),
    makeVirtualFile('vid-3', 'D:\\Client_Renders\\Atrium_Walkthrough.mkv', 289_406_976, '2026-08-03T13:20:00Z', 'ATRIUM_MKV_MASTER'),
    makeVirtualFile('vid-4', 'C:\\Users\\Waheed\\Downloads\\ScreenCapture_Tutorial.webm', 64_225_280, '2026-10-11T19:05:00Z', 'TUTORIAL_WEBM_01'),

    // Audio across C:, D:, G:
    makeVirtualFile('aud-1', 'D:\\Audio_Mastering\\Podcast_Ep14_Master.flac', 74_182_400, '2026-05-19T09:30:00Z', 'PODCAST_EP14_FLAC'),
    makeVirtualFile('aud-2', 'G:\\Voice_Memos\\Interview_Cairo_Field.mp3', 18_432_000, '2026-07-22T15:10:00Z', 'CAIRO_VOICE_MP3'),
    makeVirtualFile('aud-3', 'C:\\Users\\Waheed\\Music\\Ambient_Studio_Bed.wav', 52_428_800, '2026-04-02T12:00:00Z', 'AMBIENT_WAV_01'),

    // High-resolution sharp images + exact duplicate + genuinely blurred / low-res variants
    makeVirtualFile('img-1', 'G:\\Camera_Imports\\DSC_0412_Alps.jpg', 4_820_480, '2026-07-04T07:45:00Z', 'ALPS_RAW_PHOTO_BYTE_STREAM', {
      sourceImageUrl: IMG_MOUNTAIN,
      targetWidth: 1600,
      targetHeight: 1200,
      blurPx: 0,
    }),
    makeVirtualFile('img-2', 'C:\\Users\\Waheed\\Desktop\\Mountain_Wallpaper_Backup.jpg', 4_820_480, '2026-10-18T11:30:00Z', 'ALPS_RAW_PHOTO_BYTE_STREAM', {
      sourceImageUrl: IMG_MOUNTAIN,
      targetWidth: 1600,
      targetHeight: 1200,
      blurPx: 0,
    }),
    makeVirtualFile('img-3', 'G:\\Camera_Imports\\DSC_0413_Alps_OutOfFocus.jpg', 214_400, '2026-07-04T07:46:00Z', 'ALPS_BLURRY_SHOT', {
      sourceImageUrl: IMG_MOUNTAIN,
      targetWidth: 1200,
      targetHeight: 900,
      blurPx: 7,
    }),
    makeVirtualFile('img-4', 'D:\\Product_Shots\\Rangefinder_Leica_Studio.png', 6_340_000, '2026-08-19T14:22:00Z', 'CAMERA_STUDIO_PNG', {
      sourceImageUrl: IMG_CAMERA,
      targetWidth: 1600,
      targetHeight: 1200,
      blurPx: 0,
    }),
    makeVirtualFile('img-5', 'C:\\Users\\Waheed\\Downloads\\thumb_camera_whatsapp.jpg', 26_400, '2026-09-02T08:15:00Z', 'CAMERA_TINY_THUMB', {
      sourceImageUrl: IMG_CAMERA,
      targetWidth: 320,
      targetHeight: 240,
      blurPx: 3,
    }),
    makeVirtualFile('img-6', 'G:\\Architecture\\Atrium_Daylight_Hero.jpg', 5_190_000, '2026-09-12T10:50:00Z', 'ATRIUM_CRISP_JPG', {
      sourceImageUrl: IMG_ATRIUM,
      targetWidth: 1600,
      targetHeight: 1200,
      blurPx: 0,
    }),
    makeVirtualFile('img-7', 'H:\\Unsorted_Mobile\\IMG_Atrium_MotionBlur.jpg', 184_320, '2026-09-12T10:52:00Z', 'ATRIUM_MOTION_BLUR', {
      sourceImageUrl: IMG_ATRIUM,
      targetWidth: 800,
      targetHeight: 600,
      blurPx: 8,
    }),
    makeVirtualFile('img-8', 'D:\\Scans\\Blueprint_Spec_A101.jpg', 3_410_000, '2026-10-01T13:15:00Z', 'BLUEPRINT_SCAN_CRISP', {
      sourceImageUrl: IMG_BLUEPRINT,
      targetWidth: 1200,
      targetHeight: 1600,
      blurPx: 0,
    }),

    // Documents (including cross-drive exact duplicate)
    makeVirtualFile('doc-1', 'D:\\Contracts\\Q4_Architecture_Spec.pdf', 3_245_120, '2026-03-11T09:00:00Z', 'Q4_SPEC_PDF_HASH_MATCH'),
    makeVirtualFile('doc-2', 'C:\\Users\\Waheed\\Documents\\Copy_of_Spec_Final_v2.pdf', 3_245_120, '2026-11-05T16:20:00Z', 'Q4_SPEC_PDF_HASH_MATCH'),
    makeVirtualFile('doc-3', 'D:\\Finance\\Annual_Ledger_2026.xlsx', 1_420_000, '2026-11-18T11:10:00Z', 'LEDGER_XLSX_2026'),
    makeVirtualFile('doc-4', 'C:\\Users\\Waheed\\Downloads\\Client_Requirements_AR.docx', 842_000, '2026-10-29T18:05:00Z', 'REQ_DOCX_AR'),
    makeVirtualFile('doc-5', 'G:\\Field_Notes\\sensor_calibration.csv', 194_560, '2026-08-27T07:55:00Z', 'CALIBRATION_CSV'),

    // Archives & Executables
    makeVirtualFile('arc-1', 'C:\\Users\\Waheed\\Downloads\\Masar_Assets_Bundle.zip', 142_606_336, '2026-09-30T12:40:00Z', 'ASSETS_BUNDLE_ZIP'),
    makeVirtualFile('arc-2', 'H:\\Software_Installers\\ffmpeg-7.1-win64.7z', 89_128_960, '2026-07-15T15:00:00Z', 'FFMPEG_7Z'),
    makeVirtualFile('arc-3', 'C:\\Users\\Waheed\\Downloads\\vc_redist.x64.exe', 25_690_112, '2026-06-05T10:12:00Z', 'VCREDIST_EXE'),

    // Others
    makeVirtualFile('oth-1', 'D:\\Models\\atrium_rig.blend', 44_040_192, '2026-10-08T21:15:00Z', 'ATRIUM_BLEND_FILE'),
  ];
}
