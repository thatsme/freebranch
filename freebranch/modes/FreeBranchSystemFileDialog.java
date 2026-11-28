/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2026  Joerg Mueller, Daniel Polansky, Christian Foltin and others.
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
 */

package freebranch.modes;

import java.awt.Component;
import java.awt.HeadlessException;
import java.io.File;

import javax.swing.JFileChooser;
import javax.swing.filechooser.FileFilter;

import com.formdev.flatlaf.util.SystemFileChooser;

/**
 * The operating system's own Open and Save dialogs (Windows, macOS, Linux)
 * through FlatLaf. Filters that know their extensions
 * ({@link FileExtensionFilter}) become filters of the dialog; others are
 * left out (all files are shown). Results use the JFileChooser constants
 * like the other FreeBranch file dialogs.
 */
public class FreeBranchSystemFileDialog implements FreeBranchFileDialog {

	private final SystemFileChooser mChooser = new SystemFileChooser();
	private DirectoryResultListener mListener;

	public int showOpenDialog(Component pParent) throws HeadlessException {
		return result(mChooser.showOpenDialog(pParent));
	}

	public int showSaveDialog(Component pParent) throws HeadlessException {
		return result(mChooser.showSaveDialog(pParent));
	}

	private int result(int r) {
		if (r != SystemFileChooser.APPROVE_OPTION) {
			return JFileChooser.CANCEL_OPTION;
		}
		File chosen = mChooser.getSelectedFile();
		if (mListener != null && chosen != null) {
			try {
				File dir = chosen.isDirectory()
						&& mChooser.isDirectorySelectionEnabled() ? chosen
						: chosen.getParentFile();
				if (dir != null) {
					mListener.setChosenDirectory(dir);
				}
			} catch (Exception e) {
				freebranch.main.Resources.getInstance().logException(e);
			}
		}
		return JFileChooser.APPROVE_OPTION;
	}

	public void setDialogTitle(String pDialogTitle) {
		mChooser.setDialogTitle(pDialogTitle);
	}

	private SystemFileChooser.FileFilter convert(FileFilter pFilter) {
		if (pFilter instanceof FileExtensionFilter) {
			FileExtensionFilter f = (FileExtensionFilter) pFilter;
			String[] extensions = f.getExtensions();
			if (extensions != null && extensions.length > 0) {
				String description = f.getDescription();
				return new SystemFileChooser.FileNameExtensionFilter(
						description != null ? description : extensions[0],
						extensions);
			}
		}
		return null;
	}

	public void addChoosableFileFilterAsDefault(FileFilter pFilter) {
		SystemFileChooser.FileFilter f = convert(pFilter);
		if (f != null) {
			mChooser.addChoosableFileFilter(f);
			mChooser.setFileFilter(f);
			if (f instanceof SystemFileChooser.FileNameExtensionFilter) {
				// Windows adds it when the name has none
				mChooser.putPlatformProperty(
						SystemFileChooser.WINDOWS_DEFAULT_EXTENSION,
						((SystemFileChooser.FileNameExtensionFilter) f)
								.getExtensions()[0]);
			}
		}
	}

	public void addChoosableFileFilter(FileFilter pFilter) {
		SystemFileChooser.FileFilter f = convert(pFilter);
		if (f != null) {
			mChooser.addChoosableFileFilter(f);
		}
	}

	public void setFileSelectionMode(int pMode) {
		mChooser.setFileSelectionMode(pMode == JFileChooser.DIRECTORIES_ONLY ? SystemFileChooser.DIRECTORIES_ONLY
				: pMode == JFileChooser.FILES_AND_DIRECTORIES ? SystemFileChooser.FILES_AND_DIRECTORIES
						: SystemFileChooser.FILES_ONLY);
	}

	public void setMultiSelectionEnabled(boolean pB) {
		mChooser.setMultiSelectionEnabled(pB);
	}

	public boolean isMultiSelectionEnabled() {
		return mChooser.isMultiSelectionEnabled();
	}

	public File[] getSelectedFiles() {
		return mChooser.getSelectedFiles();
	}

	public File getSelectedFile() {
		return mChooser.getSelectedFile();
	}

	public void setCurrentDirectory(File pLastCurrentDir) {
		mChooser.setCurrentDirectory(pLastCurrentDir);
	}

	public void setSelectedFile(File pFile) {
		mChooser.setSelectedFile(pFile);
	}

	public void registerDirectoryResultListener(
			DirectoryResultListener pDirectoryResultListener) {
		mListener = pDirectoryResultListener;
	}
}
