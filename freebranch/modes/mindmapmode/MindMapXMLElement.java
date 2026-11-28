/*FreeMind - A Program for creating and viewing Mindmaps
 *Copyright (C) 2000-2001  Joerg Mueller <joergmueller@bigfoot.com>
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


package freebranch.modes.mindmapmode;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Vector;

import freebranch.main.FreeBranchMain;
import freebranch.main.XMLElement;
import freebranch.modes.ArrowLinkAdapter;
import freebranch.modes.ArrowLinkTarget;
import freebranch.modes.CloudAdapter;
import freebranch.modes.EdgeAdapter;
import freebranch.modes.MindMap;
import freebranch.modes.ModeController;
import freebranch.modes.NodeAdapter;
import freebranch.modes.XMLElementAdapter;

public class MindMapXMLElement extends XMLElementAdapter {

	// Logging:
	private static java.util.logging.Logger logger;

	public MindMapXMLElement(ModeController pModeController) {
		super(pModeController);
		init();
	}

	protected MindMapXMLElement(ModeController pModeController,
			Vector ArrowLinkAdapters, HashMap IDToTarget) {
		super(pModeController, ArrowLinkAdapters, IDToTarget);
		init();
	}

	/**
     *
     */
	private void init() {
		if (logger == null) {
			logger = getFrame().getLogger(this.getClass().getName());
		}
	}

	/** abstract method to create elements of my type (factory). */
	protected XMLElement createAnotherElement() {
		// We do not need to initialize the things of XMLElement.
		return new MindMapXMLElement(mModeController, mArrowLinkAdapters,
				mIdToTarget);
	}

	protected NodeAdapter createNodeAdapter(FreeBranchMain frame, String nodeClass) {
		if (nodeClass == null) {
			return new MindMapNodeModel(frame, getMap());
		}
		// reflection:
		try {
			// construct class loader:
			ClassLoader loader = this.getClass().getClassLoader();
			// constructed.
			Class nodeJavaClass = Class.forName(nodeClass, true, loader);
			Class[] constrArgs = new Class[] { Object.class,
					FreeBranchMain.class, MindMap.class };
			Object[] constrObjs = new Object[] { null, frame, getMap() };
			Constructor constructor = nodeJavaClass.getConstructor(constrArgs);
			NodeAdapter nodeImplementor = (NodeAdapter) constructor
					.newInstance(constrObjs);
			return nodeImplementor;
		} catch (Exception e) {
			freebranch.main.Resources.getInstance().logException(e,
					"Error occurred loading node implementor: " + nodeClass);
			// the best we can do is to return the normal class:
			NodeAdapter node = new MindMapNodeModel(frame, getMap());
			return node;
		}
	}

	protected EdgeAdapter createEdgeAdapter(NodeAdapter node, FreeBranchMain frame) {
		return new MindMapEdgeModel(node, frame);
	}

	protected CloudAdapter createCloudAdapter(NodeAdapter node,
			FreeBranchMain frame) {
		return new MindMapCloudModel(node, frame);
	}

	protected ArrowLinkAdapter createArrowLinkAdapter(NodeAdapter source,
			NodeAdapter target, FreeBranchMain frame) {
		return new MindMapArrowLinkModel(source, target, frame);
	}

	protected ArrowLinkTarget createArrowLinkTarget(NodeAdapter source,
			NodeAdapter target, FreeBranchMain frame) {
		return new ArrowLinkTarget(source, target, frame);
	}
	
	protected NodeAdapter createEncryptedNode(String additionalInfo) {
		NodeAdapter node = createNodeAdapter(frame,
				EncryptedMindMapNode.class.getName());
		setUserObject(node);
		copyAttributesToNode(node);
		node.setAdditionalInfo(additionalInfo);
		return node;
	}

}
