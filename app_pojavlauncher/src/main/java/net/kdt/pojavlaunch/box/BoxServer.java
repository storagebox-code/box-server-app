package net.kdt.pojavlaunch.box;

import android.app.Activity;
import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kdt.mcgui.ProgressLayout;

import net.kdt.pojavlaunch.PojavApplication;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.modloaders.ModloaderDownloadListener;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModLoader;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.modloaders.modpacks.api.ModrinthApi;
import net.kdt.pojavlaunch.modloaders.modpacks.api.NotificationDownloadListener;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.DownloaderProgressWrapper;
import net.kdt.pojavlaunch.utils.DownloadUtils;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * 서버 전용 기능 (BOX 런처 메이커).
 * assets/box/server.json 에 적힌 서버의 모드팩(.mrpack)을 받아서 하나의 고정된 프로필로 설치·업데이트하고,
 * 그 프로필을 자동으로 골라 둬요. 업데이트할 때 mods 폴더만 새로 깔고, 월드·설정·스크린샷은 그대로 둬요.
 */
public final class BoxServer {
    private static final String TAG = "BoxServer";
    private static final String PREF_VERSION = "box_pack_version";
    private static final String INSTANCE_DIR = "custom_instances/box-server";
    private static volatile boolean sRunning = false;

    private BoxServer() {}

    /** 서버 프로필 키 (LauncherProfiles 가 UUID 키만 허용해서 이름으로 고정 UUID 를 만들어요) */
    public static String profileKey() {
        return UUID.nameUUIDFromBytes("box-server".getBytes(StandardCharsets.UTF_8)).toString();
    }

    /** assets/box/server.json (없으면 null → 일반 Amethyst 처럼 동작) */
    public static JsonObject config(Context ctx) {
        try (InputStream in = ctx.getAssets().open("box/server.json")) {
            byte[] buf = new byte[in.available()];
            int off = 0;
            while (off < buf.length) {
                int n = in.read(buf, off, buf.length - off);
                if (n < 0) break;
                off += n;
            }
            JsonObject o = JsonParser.parseString(new String(buf, 0, off, StandardCharsets.UTF_8)).getAsJsonObject();
            return o.has("packInfoUrl") ? o : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static String str(JsonObject o, String key, String def) {
        return o != null && o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : def;
    }

    /** 런처가 켜질 때 한 번 부르면 돼요 (백그라운드로 확인·설치) */
    public static void sync(Activity activity) {
        JsonObject cfg = config(activity);
        if (cfg == null || sRunning) return;
        sRunning = true;
        PojavApplication.sExecutorService.execute(() -> {
            ProgressKeeper.submitProgress(SYNC_TASK, 0, R.string.box_syncing);
            try {
                doSync(activity, cfg);
            } catch (Throwable e) {
                Log.e(TAG, "server sync failed", e);
                toast(activity, activity.getString(R.string.box_sync_failed, String.valueOf(e.getMessage())));
            } finally {
                ProgressLayout.clearProgress(ProgressLayout.INSTALL_MODPACK);
                ProgressLayout.clearProgress(SYNC_TASK);
                sRunning = false;
            }
        });
    }

    private static void doSync(Activity activity, JsonObject cfg) throws Exception {
        String infoUrl = str(cfg, "packInfoUrl", "");
        String name = str(cfg, "name", activity.getString(R.string.app_name));
        JsonObject info = JsonParser.parseString(DownloadUtils.downloadString(infoUrl)).getAsJsonObject();
        String version = str(info, "versionId", "");
        String packUrl = new URL(new URL(infoUrl), str(info, "url", "")).toString();
        String sha1 = str(info, "sha1", null);

        File dest = new File(Tools.DIR_GAME_HOME, INSTANCE_DIR);
        if (LauncherProfiles.mainProfileJson == null) LauncherProfiles.load();
        String key = profileKey();
        MinecraftProfile existing = LauncherProfiles.mainProfileJson.profiles.get(key);
        String installed = LauncherPreferences.DEFAULT_PREF.getString(PREF_VERSION, "");

        if (existing != null && dest.isDirectory() && version.equals(installed) && loaderReady(existing.lastVersionId)) {
            select(key);
            return; // 이미 최신
        }

        toast(activity, activity.getString(existing == null ? R.string.box_installing : R.string.box_updating, name));
        File pack = new File(Tools.DIR_CACHE, "box-server.mrpack");
        //noinspection ResultOfMethodCallIgnored 지난번에 받다 만 파일
        pack.delete();
        DownloadUtils.ensureSha1(pack, sha1, (java.util.concurrent.Callable<Void>) () -> {
            DownloadUtils.downloadFileMonitored(packUrl, pack, new byte[65536],
                    new DownloaderProgressWrapper(R.string.modpack_download_downloading_metadata, ProgressLayout.INSTALL_MODPACK));
            return null;
        });

        // 지난 버전 모드는 지우고 새로 깔아요 (서버와 모드가 똑같아야 접속돼요)
        deleteRecursive(new File(dest, "mods"));
        ModLoader loader = new ModrinthApi().installMrpackTo(pack, dest);
        //noinspection ResultOfMethodCallIgnored
        pack.delete();

        MinecraftProfile profile = existing != null ? existing : MinecraftProfile.getDefaultProfile();
        profile.name = name;
        profile.gameDir = "./" + INSTANCE_DIR;
        String mc = str(cfg, "minecraft", null);
        if (loader != null && loader.getVersionId() != null) profile.lastVersionId = loader.getVersionId();
        else if (mc != null) profile.lastVersionId = mc;
        LauncherProfiles.mainProfileJson.profiles.put(key, profile);
        LauncherProfiles.write();
        select(key);

        // 모드 로더(Fabric 등) 설치: 실패하면 버전을 저장하지 않아서 다음에 앱을 열 때 다시 시도해요
        if (loader != null) installLoader(activity, loader);
        if (!loaderReady(profile.lastVersionId)) throw new IOException(activity.getString(R.string.box_loader_missing, profile.lastVersionId));
        LauncherPreferences.DEFAULT_PREF.edit().putString(PREF_VERSION, version).apply();
        toast(activity, activity.getString(R.string.box_ready, name));
    }

    private static final String SYNC_TASK = "box_server_sync";

    /** Fabric·Quilt 는 버전 JSON 이 있어야 실행돼요 (Forge·NeoForge 는 설치 프로그램이 따로 확인해요) */
    private static boolean loaderReady(String versionId) {
        if (versionId == null) return false;
        if (!versionId.startsWith("fabric-loader-") && !versionId.startsWith("quilt-loader-")) return true;
        return new File(Tools.DIR_HOME_VERSION, versionId + "/" + versionId + ".json").isFile();
    }

    private static void installLoader(Activity activity, ModLoader loader) throws IOException {
        ModloaderDownloadListener notify = new NotificationDownloadListener(activity, loader);
        final Exception[] error = {null};
        final boolean[] missing = {false};
        Runnable task = loader.getDownloadTask(new ModloaderDownloadListener() {
            @Override public void onDownloadFinished(java.io.File f) { notify.onDownloadFinished(f); }
            @Override public void onDataNotAvailable() { missing[0] = true; }
            @Override public void onDownloadError(Exception e) { error[0] = e; }
        });
        if (task == null) return;
        for (int attempt = 0; attempt < 3; attempt++) {
            error[0] = null;
            missing[0] = false;
            task.run();
            if (error[0] == null && !missing[0]) return;
            try { Thread.sleep(1500L * (attempt + 1)); } catch (InterruptedException ignored) { }
        }
        if (missing[0]) throw new IOException(activity.getString(R.string.box_loader_unavailable, loader.getVersionId()));
        throw new IOException(String.valueOf(error[0] != null ? error[0].getMessage() : "loader"), error[0]);
    }

    private static void select(String key) {
        LauncherPreferences.DEFAULT_PREF.edit().putString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, key).apply();
        ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, key);
    }

    private static void toast(Activity activity, String text) {
        activity.runOnUiThread(() -> Toast.makeText(activity, text, Toast.LENGTH_LONG).show());
    }

    private static void deleteRecursive(File f) {
        if (!f.exists()) return;
        File[] children = f.listFiles();
        if (children != null) for (File c : children) deleteRecursive(c);
        //noinspection ResultOfMethodCallIgnored
        f.delete();
    }
}
