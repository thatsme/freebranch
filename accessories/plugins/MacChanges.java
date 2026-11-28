/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2004  Joerg Mueller, Daniel Polansky, Christian Foltin and others.
 *
 *See COPYING for Details
 *
 *This program is free software; you can redistribute it and/or
 *modify it under the terms of the GNU General Public License
 *as published by the Free Software Foundation; either version 2
 *of the License, or (at your option) any later version.
 *
 *This program is distributed in the hope that it will be useful,
 *but WITHOUT ANY WARRANTY; without even the implied warranty of
 *MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *GNU General Public License for more details.
 *
 *You should have received a copy of the GNU General Public License
 *along with this program; if not, write to the Free Software
 *Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
 *
 * Created on 25.08.2004
 */
/*$Id: MacChanges.java,v 1.1.4.6.2.9 2009/05/19 18:28:12 christianfoltin Exp $*/
package accessories.plugins;

import java.awt.Desktop;
import java.awt.desktop.AboutEvent;
import java.awt.desktop.AboutHandler;
import java.awt.desktop.OpenFilesEvent;
import java.awt.desktop.OpenFilesHandler;
import java.awt.desktop.PreferencesEvent;
import java.awt.desktop.PreferencesHandler;
import java.awt.desktop.QuitEvent;
import java.awt.desktop.QuitHandler;
import java.awt.desktop.QuitResponse;
import java.io.File;
import java.io.UnsupportedEncodingException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import javax.swing.SwingUtilities;

import freebranch.controller.Controller;
import freebranch.controller.Controller.LocalLinkConverter;
import freebranch.controller.MapModuleManager;
import freebranch.main.FreeBranchMain;
import freebranch.main.FreeBranchMain.StartupFileOpener;
import freebranch.main.Tools;

/**
 * This plugin changes some things for mac users: the application menu
 * (About, Preferences, Quit) and files opened from the Finder go to
 * FreeBranch. Uses java.awt.Desktop, the replacement of com.apple.eawt.
 *
 * @author foltin
 */
public class MacChanges implements AboutHandler, PreferencesHandler,
		QuitHandler, OpenFilesHandler, StartupFileOpener {

	private Logger logger;

	private static boolean handlersInstalled = false;

	private final FreeBranchMain mFrame;

	/**
	 * Maps opened from the Finder while FreeBranch starts: opened by the
	 * startup after the maps of the last session ({@link #openStartupFiles}).
	 */
	private final List<File> mPendingFiles = new ArrayList<>();

	private boolean mStartupFilesOpened = false;

	public MacChanges(FreeBranchMain pFrame) {
		mFrame = pFrame;
		logger = pFrame.getLogger(this.getClass().getName());
		logger.info("Performing Mac Changes.");
		pFrame.setProperty("keystroke_add_child",
				pFrame.getProperty("keystroke_add_child_mac"));
		pFrame.setProperty("load_new_map_when_no_other_is_specified", "false");
		Controller.localDocumentationLinkConverter = new LocalLinkConverter() {

			public URL convertLocalLink(String link)
					throws MalformedURLException {
				try {
					return Tools.fileToUrl(new File(Tools.getFreeBranchBasePath()
							+ File.separator + link));
				} catch (UnsupportedEncodingException e) {
					freebranch.main.Resources.getInstance().logException(e);
					return null;
				}
			}
		};
		if (!handlersInstalled && Desktop.isDesktopSupported()) {
			logger.info("Adding application handlers.");
			Desktop desktop = Desktop.getDesktop();
			setHandler(desktop, Desktop.Action.APP_ABOUT,
					() -> desktop.setAboutHandler(this));
			setHandler(desktop, Desktop.Action.APP_PREFERENCES,
					() -> desktop.setPreferencesHandler(this));
			setHandler(desktop, Desktop.Action.APP_QUIT_HANDLER,
					() -> desktop.setQuitHandler(this));
			setHandler(desktop, Desktop.Action.APP_OPEN_FILE,
					() -> desktop.setOpenFileHandler(this));
			handlersInstalled = true;
		}
		logger.info("Performed Mac Changes.");
	}

	private void setHandler(Desktop pDesktop, Desktop.Action pAction,
			Runnable pSetter) {
		if (pDesktop.isSupported(pAction)) {
			pSetter.run();
		}
	}

	public void handleQuitRequestWith(QuitEvent pEvent, QuitResponse pResponse) {
		// FreeBranch asks about unsaved maps and exits itself when the user
		// confirms, so the system quit is cancelled here.
		pResponse.cancelQuit();
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				mFrame.getController().quit.actionPerformed(null);
			}
		});
	}

	public void handleAbout(AboutEvent pEvent) {
		mFrame.getController().about.actionPerformed(null);
	}

	/**
	 * Maps opened from the Finder (also the ones FreeBranch was started
	 * with). The event comes on the event thread; during startup the maps
	 * wait until the startup has loaded the maps of the last session, as
	 * both would otherwise be loaded at the same time.
	 */
	public void openFiles(OpenFilesEvent pEvent) {
		List<File> files = new ArrayList<>(pEvent.getFiles());
		synchronized (mPendingFiles) {
			if (!mStartupFilesOpened) {
				logger.info("Opening during startup: " + files);
				mPendingFiles.addAll(files);
				return;
			}
		}
		openLater(files);
	}

	public boolean openStartupFiles() {
		List<File> files;
		synchronized (mPendingFiles) {
			mStartupFilesOpened = true;
			files = new ArrayList<>(mPendingFiles);
			mPendingFiles.clear();
		}
		// on the startup thread, like the other maps of the start
		for (File file : files) {
			openFile(file);
		}
		return !files.isEmpty();
	}

	private void openLater(final List<File> pFiles) {
		if (pFiles.isEmpty()) {
			return;
		}
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				for (File file : pFiles) {
					openFile(file);
				}
			}
		});
	}

	/** Opens a map, or shows it when it is open already. */
	private void openFile(File pFile) {
		try {
			URL url = Tools.fileToUrl(pFile);
			MapModuleManager maps = mFrame.getController().getMapModuleManager();
			String open = maps.checkIfFileIsAlreadyOpened(url);
			if (open != null) {
				logger.info("Showing " + pFile);
				maps.tryToChangeToMapModule(open);
			} else {
				logger.info("Opening " + pFile);
				mFrame.getController().getModeController().load(url);
			}
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
		}
	}

	public void handlePreferences(PreferencesEvent pEvent) {
		mFrame.getController().propertyAction.actionPerformed(null);
	}
}
