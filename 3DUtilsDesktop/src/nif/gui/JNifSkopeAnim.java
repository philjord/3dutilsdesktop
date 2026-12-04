package nif.gui;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.prefs.Preferences;

import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileFilter;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import org.jogamp.java3d.BoundingSphere;
import org.jogamp.java3d.Bounds;
import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.Node;

import bsa.gui.BSAFileSetWithStatus;
import nif.character.AttachedParts;
import nif.character.NifCharacter;
import nif.character.NifCharacterTes3;
import nif.character.NifJ3dSkeletonRoot;
import nif.j3d.J3dNiSkinInstance;
import nif.j3d.animation.tes3.J3dNiSequenceStreamHelper;
import nif.shader.NiGeometryAppearanceShader;
import tools.swing.DetailsFileChooser;
import tools.swing.TitledJFileChooser;
import utils.source.MediaSources;

/**
 * Usage note
 * You must select a skeleton at least
 * If you cancel on skins it will show only bones
 * If you cancel on animation select it will show the bind pose with no animations 
 * 
 * 
 * 	// morrowind in this tool doesn't attach skins, but they are clearly in the explorer
	// obliv, fallout3,skyrim all good
	/// 
	// fallout4 shows skele cubes but no skin
Exception occured in file meshes/actors/deathclaw/deathclaw.nif
java.lang.NegativeArraySizeException: -225640047
	at nif.niobject.bs.BSSubIndexTriShape$BSSITSSegment.<init>(BSSubIndexTriShape.java:70)
	
	
	// fallout 76 shows skele with skinny skin (also seen in fallout 4?)
	/// hkxContents.get(0) == null in HKX Header: nif.niobject.hkx.reader.TAG0Reader$Havok_Version@2adc08f9
java.lang.NullPointerException
	at nif.character.HkJ3dRoot.setAnimatedSkeleton(HkJ3dRoot.java:45)
	at nif.character.NifCharacter.updateAnimation(NifCharacter.java:328)
	
	//
	// starfield shows skele no skin, and af file need decoding
 * @author philip
 *
 */
public class JNifSkopeAnim extends JNifSkope {

	//seqFrame is only for Tes3
	private JFrame tes3SeqFrame;
	
	public JNifSkopeAnim(BSAFileSetWithStatus parentBsaFileSet) {
		super(parentBsaFileSet);
		NiGeometryAppearanceShader.OUTPUT_BINDINGS = false;
		
	}

	public void display(String skeletonNifFile, ArrayList<String> skinNifFiles, File kff) {
		display(skeletonNifFile, skinNifFiles, kff != null ? kff.getAbsolutePath() : null);
	}

	public void display(String skeletonNifFile, ArrayList<String> skinNifFiles, String animationFile) {
		simpleUniverse.getCanvas().getGLWindow().setTitle("Animation: " + animationFile);
		modelGroup.removeAllChildren();

		BranchGroup bg = new BranchGroup();
		bg.setCapability(BranchGroup.ALLOW_DETACH);

		NifJ3dSkeletonRoot.showBoneMarkers = true;
		J3dNiSkinInstance.showSkinBoneMarkers = false;//TODO: this doesn't show anything?
		MediaSources mediaSources = new MediaSources(meshSource, textureSource, null);

		ArrayList<String> idleAnimations = new ArrayList<String>();

		if (animationFile != null) {
			idleAnimations.add(animationFile);
		}

		// now add the root to the scene so the controller sequence is live
		NifCharacter nifCharacter = new NifCharacter(skeletonNifFile, skinNifFiles, mediaSources);
		nifCharacter.setIdleAnimations(idleAnimations);
		nifCharacter.setCapability(Node.ALLOW_BOUNDS_READ);
		bg.addChild(nifCharacter);

		modelGroup.addChild(bg);

		Bounds bound = nifCharacter.getBounds();
		// characters have big overly bounds reduce by 1/8
		if (bound instanceof BoundingSphere) {
			bound = new BoundingSphere(bound);
			((BoundingSphere)bound).setRadius(((BoundingSphere)bound).getRadius() / 8f);
		}

		// note assumes char at 0,0,0
		simpleCameraHandler.viewBounds(bound);

	}

	/**
	 * Only element 0 of skinNifFiles is passed to the character, via AttachedParts.Root
	 * @param skeletonNifFile
	 * @param skinNifFiles
	 */
	public void displayTes3(String skeletonNifFile, ArrayList<String> skinNifFiles) {
		modelGroup.removeAllChildren();

		BranchGroup bg = new BranchGroup();
		bg.setCapability(BranchGroup.ALLOW_DETACH);

		NifJ3dSkeletonRoot.showBoneMarkers = true;
		J3dNiSkinInstance.showSkinBoneMarkers = false;//TODO: this doesn't show anything?
		MediaSources mediaSources = new MediaSources(meshSource, textureSource, null);

		AttachedParts attachedParts = new AttachedParts();
		attachedParts.addPart(AttachedParts.Part.Root, skinNifFiles.get(0));

		final NifCharacterTes3 nifCharacter = new NifCharacterTes3(skeletonNifFile, attachedParts, mediaSources);
		nifCharacter.setCapability(Node.ALLOW_BOUNDS_READ);
		bg.addChild(nifCharacter);

		modelGroup.addChild(bg);
		simpleCameraHandler.viewBounds(nifCharacter.getBounds());

		// now display in a JFrame all sequences from the kf file for user to pickage
		J3dNiSequenceStreamHelper j3dNiSequenceStreamHelper = nifCharacter.getJ3dNiSequenceStreamHelper();

		tes3SeqFrame = new JFrame("Select Sequence");
		tes3SeqFrame.setSize(200, 600);
		tes3SeqFrame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

		final DefaultTableModel tableModel = new DefaultTableModel(new String[] {"FireName", "Length (ms)",}, 0) {
			@Override
			public boolean isCellEditable(int row, int column) {
				return false; // disallow editing of the table
			}

			@Override
			public Class<? extends Object> getColumnClass(int c) {
				return getValueAt(0, c).getClass();
			}
		};

		for (String fireName : j3dNiSequenceStreamHelper.getAllSequences()) {
			long len = j3dNiSequenceStreamHelper.getSequence(fireName).getLengthMS();
			tableModel.addRow(new Object[] {fireName, len});
		}
		final JTable table = new JTable(tableModel);
		table.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				String newAnimation = (String)tableModel
						.getValueAt(table.convertRowIndexToModel(table.getSelectedRow()), 0);
				System.out.println("newAnimation addToQueue " + newAnimation);
				nifCharacter.addToQueue(newAnimation, false);
			}

		});

		table.setRowSorter(new TableRowSorter<DefaultTableModel>(tableModel));

		tes3SeqFrame.getContentPane().add(new JScrollPane(table));

		tes3SeqFrame.setVisible(true);
	}


	@Override
	public void close() {
		super.close();
		if (tes3SeqFrame != null) {
			tes3SeqFrame.dispose();
		}
	}
	

	//***************************************
	//Below here are the older File System based methods, for cycling through directories etc

	public void doOldSkoolDisplay() {
		try {
			// pick the nif model
			Preferences prefs = Preferences.userNodeForPackage(JNifSkopeAnim.class);
			String baseDir = prefs.get("skeletonNifModelFile", System.getProperty("user.dir"));
			TitledJFileChooser skeletonFc = new TitledJFileChooser(baseDir);
			skeletonFc.setDialogTitle("Select Skeleton");
			skeletonFc.setFileSelectionMode(JFileChooser.FILES_ONLY);
			skeletonFc.setMultiSelectionEnabled(false);
			skeletonFc.setFileFilter(new FileFilter() {
				@Override
				public boolean accept(File f) {
					String fname = f.getName().toLowerCase();
					return f.isDirectory()	|| fname.contains("skeleton")
							|| (fname.contains("xbase_anim") && fname.endsWith(".nif"));
				}

				@Override
				public String getDescription() {
					return "Skeleton Files";
				}
			});

			skeletonFc.showOpenDialog(null);
			String skeletonNifModelFile;
			if (skeletonFc.getSelectedFile() != null) {
				skeletonNifModelFile = skeletonFc.getSelectedFile().getCanonicalPath();
				prefs.put("skeletonNifModelFile", skeletonNifModelFile);

				System.out.println("Selected skeleton file: " + skeletonNifModelFile);

				TitledJFileChooser skinFc = new TitledJFileChooser(skeletonNifModelFile);
				skinFc.setDialogTitle("Select Skin(s)");
				skinFc.setFileSelectionMode(JFileChooser.FILES_ONLY);
				skinFc.setMultiSelectionEnabled(true);
				skinFc.setFileFilter(new FileNameExtensionFilter("Nif files", "nif"));
				skinFc.showOpenDialog(null);

				ArrayList<String> skinNifFiles = new ArrayList<String>();

				if (skinFc.getSelectedFile() != null) {
					File[] skinNifModelFiles = skinFc.getSelectedFiles();

					for (File skinNifModelFile : skinNifModelFiles) {
						System.out.println("Selected skin file : " + skinNifModelFile);
						skinNifFiles.add(skinNifModelFile.getCanonicalPath());
					}
				} else {
					//This is fine, just animate the bones and show them
				}
				if (!skeletonNifModelFile.toLowerCase().contains("morrowind")) {
					DetailsFileChooser dfc = new DetailsFileChooser(skeletonNifModelFile,
							new DetailsFileChooser.Listener() {
								@Override
								public void fileSelected(File file) {
									try {
										System.out.println("\tFile: " + file);
										display(skeletonNifModelFile, skinNifFiles, file);
									} catch (Exception ex) {
										ex.printStackTrace();
									}
								}

								@Override
								public void directorySelected(File dir) {
									//  ignored
								}
							});

					dfc.setFileFilter(new FileNameExtensionFilter("Kf files", "kf"));

				} else {
					//morrowind has a single kf files named after sekeleton
					displayTes3(skeletonNifModelFile, skinNifFiles);
				}
			} else {
				System.exit(0);
			}

		} catch (Exception ex) {
			ex.printStackTrace();
		}
	}

}