package net.lax1dude.eaglercraft.sp.server;

import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.google.common.collect.Lists;

import net.lax1dude.eaglercraft.internal.vfs2.VFile2;
import net.minecraft.client.AnvilConverterException;
import net.peyton.eagler.fs.WorldsDB;
import net.minecraft.util.datafix.DataFixer;
import net.minecraft.world.storage.ISaveHandler;
import net.minecraft.world.storage.SaveFormatOld;
import net.minecraft.world.storage.WorldInfo;
import net.minecraft.world.storage.WorldSummary;
import net.peyton.eagler.fs.FileUtils;

public class EaglerSaveFormat extends SaveFormatOld {

	public EaglerSaveFormat(VFile2 savesDirectoryIn, DataFixer dataFixerIn) {
		super(savesDirectoryIn, dataFixerIn);
	}

	@Override
	public String getName() {
		return "eagler";
	}

	@Override
	public ISaveHandler getSaveLoader(String s, boolean flag) {
		return new EaglerSaveHandler(this.savesDirectory, s, flag, this.dataFixer);
	}

	protected int getSaveVersion() {
		return 19133; // why notch?
	}

	@Override
	public List<WorldSummary> getSaveList() throws AnvilConverterException {
		return FileUtils.getSaveList(this.savesDirectory, this);
	}

	/**
	 * Deletes the stored data of every player except the owner, whose data lives
	 * in level.dat in singleplayer worlds.
	 */
	public void clearPlayers(String worldFolder) {
		String[] folders = new String[] { "playerdata", "players" };
		for (String folder : folders) {
			VFile2 dir = WorldsDB.newVFile(this.savesDirectory, worldFolder, folder);
			List<VFile2> files = dir.listFiles(true);
			for (int i = 0, l = files.size(); i < l; ++i) {
				files.get(i).delete();
			}
		}
	}

	/**
	 * Copies a whole world folder into a new, non-colliding folder, registers it in
	 * the worlds list and gives it the supplied display name. Returns the name of
	 * the new folder, or null if the source world does not exist.
	 */
	public String duplicateWorld(String worldFolder, String displayName) {
		VFile2 oldFolder = WorldsDB.newVFile(this.savesDirectory, worldFolder);
		if (!WorldsDB.newVFile(oldFolder, "level.dat").exists()
				&& !WorldsDB.newVFile(oldFolder, "level.dat_old").exists()) {
			return null;
		}
		String newFolderName = displayName.replace('\\', '_').replaceAll("[\\./\"]", "_");
		if (newFolderName.trim().length() == 0) {
			newFolderName = "world";
		}
		VFile2 newFolder = WorldsDB.newVFile(this.savesDirectory, newFolderName);
		while (WorldsDB.newVFile(newFolder, "level.dat").exists()
				|| WorldsDB.newVFile(newFolder, "level.dat_old").exists()) {
			newFolderName += "_";
			newFolder = WorldsDB.newVFile(this.savesDirectory, newFolderName);
		}
		String oldPath = oldFolder.getPath();
		int totalSize = 0;
		int lastUpdate = 0;
		List<VFile2> files = oldFolder.listFiles(true);
		for (int i = 0, l = files.size(); i < l; ++i) {
			VFile2 vf = files.get(i);
			String relative = vf.getPath().substring(oldPath.length() + 1);
			totalSize += VFile2.copyFile(vf, WorldsDB.newVFile(newFolder, relative));
			if (totalSize - lastUpdate > 10000) {
				lastUpdate = totalSize;
				EaglerIntegratedServerWorker.sendProgress("singleplayer.busy.duplicating", totalSize);
			}
		}
		String[] worldsTxt = FileUtils.worldsList.getAllLines();
		if (worldsTxt == null || worldsTxt.length <= 0
				|| (worldsTxt.length == 1 && worldsTxt[0].trim().length() <= 0)) {
			worldsTxt = new String[] { newFolderName };
		} else {
			String[] tmp = worldsTxt;
			worldsTxt = new String[tmp.length + 1];
			System.arraycopy(tmp, 0, worldsTxt, 0, tmp.length);
			worldsTxt[worldsTxt.length - 1] = newFolderName;
		}
		FileUtils.worldsList.setAllChars(String.join("\n", worldsTxt));
		this.renameWorld(newFolderName, displayName);
		return newFolderName;
	}

}
