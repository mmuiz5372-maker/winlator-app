package com.winlator;

import android.content.Intent;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.core.FileUtils;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;

/** SAMP Win: creates the SA-MP container once, then boots straight into it. */
public abstract class SampSetup {
    public static final String EXTRA_KEY = "samp";
    public static final int CONTROLS_PROFILE_ID = 5;
    private static final String GAME_DIR = "D:\\GTA San Andreas";

    public static void start(final MainActivity activity) {
        Intent intent = activity.getIntent();
        // Skip when the app restarts after leaving the Windows screen, or opens a specific page.
        if (intent.getIntExtra("selected_menu_item_id", 0) > 0 || intent.getIntExtra("container_id", 0) > 0 ||
            intent.getBooleanExtra("edit_input_controls", false)) return;

        ContainerManager manager = new ContainerManager(activity);
        for (Container container : manager.getContainers()) {
            if (container.getExtra(EXTRA_KEY).equals("1")) {
                launch(activity, container);
                return;
            }
        }

        try {
            JSONObject data = new JSONObject();
            data.put("name", "SA-MP");
            data.put("screenSize", "1280x720");
            data.put("desktopTheme", "LIGHT,IMAGE,#0067b8,wallpaper-1");

            activity.preloaderDialog.show(R.string.loading);
            manager.createContainerAsync(data, (container) -> {
                activity.preloaderDialog.close();
                if (container == null) return;
                container.putExtra(EXTRA_KEY, "1");
                container.saveData();
                createDesktopFiles(container);
                launch(activity, container);
            });
        }
        catch (JSONException e) {}
    }

    private static void createDesktopFiles(Container container) {
        File desktopDir = new File(container.getUserDir(), "Desktop");
        if (!desktopDir.isDirectory()) desktopDir.mkdirs();

        FileUtils.writeString(new File(desktopDir, "Main SA-MP.bat"),
            "@echo off\r\n" +
            "if not exist \"" + GAME_DIR + "\\samp.exe\" goto missing\r\n" +
            "cd /d \"" + GAME_DIR + "\"\r\n" +
            "start \"\" samp.exe\r\n" +
            "exit\r\n" +
            ":missing\r\n" +
            "echo samp.exe tiada dalam folder Download\\GTA San Andreas\r\n" +
            "echo Salin game ke folder itu, kemudian jalankan Pasang SA-MP.\r\n" +
            "pause\r\n");

        FileUtils.writeString(new File(desktopDir, "Pasang SA-MP.bat"),
            "@echo off\r\n" +
            "for %%f in (\"D:\\sa-mp-*install*.exe\") do (\r\n" +
            "  start \"\" \"%%f\"\r\n" +
            "  exit\r\n" +
            ")\r\n" +
            "echo Installer SA-MP tiada dalam folder Download.\r\n" +
            "pause\r\n");
    }

    private static void launch(MainActivity activity, Container container) {
        Intent intent = new Intent(activity, XServerDisplayActivity.class);
        intent.putExtra("container_id", container.id);
        activity.startActivity(intent);
    }
}
