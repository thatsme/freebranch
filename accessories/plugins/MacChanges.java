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
import java.util.logging.Logger;

import javax.swing.SwingUtilities;

import freebranch.controller.Controller;
import freebranch.controller.Controller.LocalLinkConverter;
import freebranch.main.FreeMindCommon;
import freebranch.main.FreeMindMain;
import freebranch.main.Tools;

/**
 * This plugin changes some things for mac users: the application menu
 * (About, Preferences, Quit) and files opened from the Finder go to
 * FreeBranch. Uses java.awt.Desktop, the replacement of com.apple.eawt.
 *
 * @author foltin
 */
public class MacChanges implements AboutHandler, PreferencesHandler,
		QuitHandler, OpenFilesHandler {

	private Logger logger;

	private static boolean handlersInstalled = false;

	private final FreeMindMain mFrame;

	private boolean mIsStartupPhase = false;

	private int loadEventsDuringStartup = 0;

	public MacChanges(FreeMindMain pFrame) {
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
					return Tools.fileToUrl(new File(Tools.getFreeMindBasePath()
							+ File.separator + link));
				} catch (UnsupportedEncodingException e) {
					freebranch.main.Resources.getInstance().logException(e);
					return null;
				}
			}
		};
		if (!handlersInstalled && Desktop.isDesktopSupported()) {
			// files opened before FreeBranch is started are delivered while
			// the handler is set: they are loaded later with the other maps.
			mIsStartupPhase = true;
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
			mIsStartupPhase = false;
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

	public void openFiles(OpenFilesEvent pEvent) {
		for (File file : pEvent.getFiles()) {
			openFile(file);
		}
	}

	private void openFile(File pFile) {
		try {
			if (mIsStartupPhase) {
				logger.info("Later loading " + pFile);
				mFrame.setProperty(FreeMindCommon.LOAD_EVENT_DURING_STARTUP
						+ loadEventsDuringStartup, pFile.getPath());
				++loadEventsDuringStartup;
			} else {
				logger.info("Direct loading " + pFile);
				mFrame.getController().getModeController()
						.load(Tools.fileToUrl(pFile));
			}
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e);
		}
	}

	public void handlePreferences(PreferencesEvent pEvent) {
		mFrame.getController().propertyAction.actionPerformed(null);
	}
}
