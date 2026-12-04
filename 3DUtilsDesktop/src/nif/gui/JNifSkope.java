package nif.gui;

import java.awt.Dimension;
import java.awt.Toolkit;
import java.util.ArrayList;
import java.util.List;

import org.jogamp.java3d.Alpha;
import org.jogamp.java3d.AmbientLight;
import org.jogamp.java3d.Appearance;
import org.jogamp.java3d.BoundingSphere;
import org.jogamp.java3d.Bounds;
import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.Canvas3D;
import org.jogamp.java3d.DirectionalLight;
import org.jogamp.java3d.GeometryArray;
import org.jogamp.java3d.Group;
import org.jogamp.java3d.JoglesPipeline;
import org.jogamp.java3d.Light;
import org.jogamp.java3d.LineArray;
import org.jogamp.java3d.Node;
import org.jogamp.java3d.PointLight;
import org.jogamp.java3d.RotationInterpolator;
import org.jogamp.java3d.Shape3D;
import org.jogamp.java3d.SpotLight;
import org.jogamp.java3d.Transform3D;
import org.jogamp.java3d.TransformGroup;
import org.jogamp.java3d.utils.shader.Cube;
import org.jogamp.java3d.utils.shader.SimpleShaderAppearance;
import org.jogamp.java3d.utils.universe.SimpleUniverse;
import org.jogamp.vecmath.Color3f;
import org.jogamp.vecmath.Point3d;
import org.jogamp.vecmath.Point3f;
import org.jogamp.vecmath.Vector3f;

import com.jogamp.newt.event.KeyAdapter;
import com.jogamp.newt.event.KeyEvent;
import com.jogamp.newt.event.WindowAdapter;
import com.jogamp.newt.event.WindowEvent;

import bsa.gui.BSAFileSetWithStatus;
import bsa.source.BsaMaterialsSource;
import bsa.source.BsaMeshSource;
import bsa.source.BsaTextureSource;
import bsaio.ArchiveEntry;
import bsaio.displayables.Displayable;
import nif.NifJ3dVisPhysRoot;
import nif.NifToJ3d;
import nif.appearance.NiGeometryAppearanceFactoryShader;
import nif.character.NifJ3dSkeletonRoot;
import nif.gui.util.ControllerInvokerThread;
import nif.j3d.J3dNiAVObject;
import nif.j3d.J3dNiSkinInstance;
import nif.j3d.animation.J3dNiGeomMorpherController;
import nif.j3d.particles.J3dNiParticleSystem;
import nif.shader.NiGeometryAppearanceShader;
import texture.CompressedTextureLoaderExt;
import tools.QueryProperties;
import tools3d.camera.simple.MyKeyboardMover;
import tools3d.camera.simple.SimpleCameraHandler;
import tools3d.utils.scenegraph.SpinTransform;
import utils.PerFrameUpdateBehavior;
import utils.PerFrameUpdateBehavior.CallBack;
import utils.source.MaterialsSource;
import utils.source.MeshSource;
import utils.source.TextureSource;

public class JNifSkope {
	public static boolean				ADD_LIGHT_LOCATION_BOX	= true;
	protected SimpleCameraHandler			simpleCameraHandler;
	private MyKeyboardMover				modelKeyboardMover;

	private TransformGroup				spinTransformGroup		= new TransformGroup();

	private TransformGroup				rotateTransformGroup	= new TransformGroup();

	private TransformGroup				modelTransformGroup		= new TransformGroup();
	protected BranchGroup					modelGroup				= new BranchGroup();

	private TransformGroup				light1CenterTrans;
	private TransformGroup				light1RadiusTrans;
	private TransformGroup				light2CenterTrans;
	private TransformGroup				light2RadiusTrans;

	private SpinTransform				spinTransform;

	private boolean						showHavok				= false;

	private boolean						showVisual				= true;

	private boolean						animateModel			= true;

	private boolean						spin					= false;

	protected SimpleUniverse			simpleUniverse;

	private BranchGroup					rootGroup				= new BranchGroup();
	private TransformGroup				rootTransformGroup		= new TransformGroup();

	private AmbientLight				ambLight;
	private DirectionalLight			dirLight;
	private PointLight					pointLight;
	private SpotLight					spotLight;

	protected static MeshSource			meshSource				= null;
	protected static TextureSource		textureSource			= null;
	private static BsaMaterialsSource	materialsSource			= null;

	public JNifSkope(BSAFileSetWithStatus parentBsaFileSet) {

		// FIXME: the holding of context may add speed but it causes the pipeline to not call releaseContext on each update pass
		// on the GLWindow Surface so the GLWindow setVisible(false) won't remove it
		// and it can't be destroyed, to fix this issue at the least stopping renderer should force a releaseCtx on the pipeline		
		JoglesPipeline.LATE_RELEASE_CONTEXT = false;

		//DDS requires no installed java3D
		if (QueryProperties.checkForInstalledJ3d()) {
			System.err.println("//DDS requires no installed java3D");
		}
		NifToJ3d.SUPPRESS_EXCEPTIONS = false;

		NiGeometryAppearanceFactoryShader.setAsDefault();

		// only load resources once 
		if (textureSource == null) {
			BSAFileSetWithStatus bsaFileSet;
			if (parentBsaFileSet == null) {
				//Test for android
				bsaFileSet = new BSAFileSetWithStatus(new String[] { //
					"D:\\game_media\\Morrowind", //use the newer one with a few bits extra in it
					"D:\\game_media\\Oblivion", //
					"D:\\game_media\\Fallout3", //
					"D:\\game_media\\FalloutNV", //
					"D:\\game_media\\Skyrim", //
					"D:\\game_media\\Fallout4", //
					"D:\\game_media\\Fallout76", //
					"D:\\game_media\\Starfield", //
				}, true, false);
			} else {
				// must create a new set that includes the sibling texture bsas
				bsaFileSet = new BSAFileSetWithStatus(new String[] {parentBsaFileSet.getName()}, true, false);
			}

			textureSource = new BsaTextureSource(bsaFileSet);
			materialsSource = new BsaMaterialsSource(bsaFileSet);
			meshSource = new BsaMeshSource(bsaFileSet);

			//TODO: clean up this stupid
			MaterialsSource.setBgsmSource(materialsSource);
			MeshSource.setMeshSource(meshSource);
		}

		// for gotye where the texture only appear in the textures folder not in a bsa use this one
		//textureSource = new FileTextureSource();

		NiGeometryAppearanceShader.OUTPUT_BINDINGS = true;

		final Canvas3D canvas3D = new Canvas3D();

		canvas3D.getGLWindow().addWindowListener(new WindowAdapter() {
			@Override
			public void windowResized(final WindowEvent e) {
				J3dNiParticleSystem.setScreenWidth(canvas3D.getGLWindow().getWidth());
			}
		});
		J3dNiParticleSystem.setScreenWidth(canvas3D.getGLWindow().getWidth());
		//J3dNiParticleSystem.setSHOW_DEBUG_LINES(true);// H to toggle

		canvas3D.getGLWindow().setWindowDestroyNotifyAction(new Runnable() {
			@Override
			public void run() {
				canvas3D.removeNotify();
			}
		});

		simpleUniverse = new SimpleUniverse(canvas3D);

		//FIXME: I should record the last location and size and reuse them if they are sensible
		canvas3D.getGLWindow().setSize(800, 600);
		Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
		canvas3D.getGLWindow().setPosition((screenSize.width / 2) - (canvas3D.getGLWindow().getWidth() / 2),
				(screenSize.height / 2) - (canvas3D.getGLWindow().getHeight() / 2));
		CompressedTextureLoaderExt.setAnisotropicFilterDegree(8);

		canvas3D.addNotify();

		rootGroup.setCapability(Group.ALLOW_CHILDREN_EXTEND);
		rootGroup.setCapability(Group.ALLOW_CHILDREN_WRITE);

		spinTransformGroup.setCapability(TransformGroup.ALLOW_TRANSFORM_READ);
		spinTransformGroup.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		spinTransformGroup.addChild(modelTransformGroup);

		modelTransformGroup.setCapability(TransformGroup.ALLOW_TRANSFORM_READ);
		modelTransformGroup.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		modelTransformGroup.addChild(rotateTransformGroup);
		modelKeyboardMover = new MyKeyboardMover(canvas3D, modelTransformGroup);

		rotateTransformGroup.addChild(modelGroup);

		modelGroup.setCapability(Group.ALLOW_CHILDREN_EXTEND);
		modelGroup.setCapability(Group.ALLOW_CHILDREN_WRITE);

		simpleCameraHandler = new SimpleCameraHandler(simpleUniverse.getViewingPlatform(), simpleUniverse.getCanvas(),
				modelGroup, rootTransformGroup, rotateTransformGroup, false);

		//FIXME: I need to closely match the nifskope lighting options, including no lighting etc!

		//NOTE!! this MUST match NifSkope for ease of shader comparision
		// Create ambient light	and add it
		Color3f alColor = new Color3f(0.1f, 0.1f, 0.1f);//middle of slider seems pretty dark to me
		ambLight = new AmbientLight(true, alColor);
		ambLight.setCapability(Light.ALLOW_INFLUENCING_BOUNDS_WRITE);
		ambLight.setCapability(Light.ALLOW_STATE_WRITE);
		ambLight.setEnable(true);
		ambLight.setInfluencingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));

		//FIXME: a dir light must always have a fixed dir why is it moving on this damn test
		//FIXME: recall normals code in shader not touched, possibly that's fine

		//Ok so by the look of it, NifSkope default spins the whole world, camera still
		// but with walk mode on you can move about the scene
		// the Frontal Lighting in NifSkope is a light from the camera not fixed to grid
		// but non-Frontal Light is an overhead light attached to grid
		// interestingly the LightDir color suggest overhead is from forward, but the light result is above

		//NOTE!! this MUST match NifSkope for ease of shader comparison
		Color3f dlColor = new Color3f(0.5f, 0.5f, 0.5f);//middle of the slider
		dirLight = new DirectionalLight(true, dlColor, new Vector3f(0f, 1f, 0f)); // debug this is position not direction
		dirLight.setCapability(Light.ALLOW_INFLUENCING_BOUNDS_WRITE);
		dirLight.setCapability(Light.ALLOW_STATE_WRITE);
		dirLight.setEnable(true);
		dirLight.setInfluencingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));

		rootGroup.addChild(ambLight);
		rootGroup.addChild(dirLight);

		//static point light
		/*Color3f plColor = new Color3f(1.0f, 0.95f, 0.95f);
		//Color3f plColor = new Color3f(0.4f, 0.4f, 0.7f);
		PointLight pLight = new PointLight(true, plColor, new Point3f(0f, 0f, 0f), new Point3f(1f, 1f, 0f));
		pLight.setCapability(Light.ALLOW_INFLUENCING_BOUNDS_WRITE);
		pLight.setInfluencingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));
		
		TransformGroup tg = new TransformGroup();
		// light is above like nifskope
		Transform3D t = new Transform3D(new Quat4f(0, 0, 0, 1), new Vector3f(0, 10, 0), 1);
		tg.setTransform(t);
		tg.addChild(new Cube(0.1f));
		tg.addChild(pLight);
		bg.addChild(tg);*/

		// Create a spinning point light		
		Color3f lColor1 = new Color3f(0.6f, 0.6f, 0.9f);//blueish
		pointLight = new PointLight(true, lColor1, new Point3f(0f, 0f, 0f), new Point3f(0f, 1.1f, 0f));
		pointLight.setCapability(Light.ALLOW_INFLUENCING_BOUNDS_WRITE);
		pointLight.setCapability(Light.ALLOW_STATE_WRITE);
		pointLight.setEnable(true);
		pointLight.setInfluencingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));

		Transform3D t2 = new Transform3D();
		Vector3f lPos1 = new Vector3f(0.0f, 0.0f, 2.0f);
		t2.set(lPos1);
		light1RadiusTrans = new TransformGroup(t2);
		light1RadiusTrans.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		light1RadiusTrans.addChild(pointLight);
		if (ADD_LIGHT_LOCATION_BOX)
			light1RadiusTrans.addChild(new Cube(0.05f, lColor1.x, lColor1.y, lColor1.z));

		TransformGroup l1RotTrans = new TransformGroup();
		l1RotTrans.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		l1RotTrans.addChild(light1RadiusTrans);

		Transform3D yAxis = new Transform3D();
		Alpha rotor1Alpha = new Alpha(-1, Alpha.INCREASING_ENABLE, 0, 0, 11000, 0, 0, 0, 0, 0);
		RotationInterpolator rotator1 = new RotationInterpolator(rotor1Alpha, l1RotTrans, yAxis, 0.0f,
				(float)Math.PI * 2.0f);
		rotator1.setSchedulingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));
		l1RotTrans.addChild(rotator1);

		light1CenterTrans = new TransformGroup();//0,0,0 default
		light1CenterTrans.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		light1CenterTrans.addChild(l1RotTrans);

		rootGroup.addChild(light1CenterTrans);

		// Create a spinning spot light		
		Color3f lColor2 = new Color3f(0.6f, 0.9f, 0.6f); //greenish
		spotLight = new SpotLight(true, lColor2, new Point3f(0f, 0f, 0f), new Point3f(2f, 0f, 0f),
				new Vector3f(0f, -1f, 0f), (float)(Math.PI / 8f), 48f);
		spotLight.setCapability(Light.ALLOW_INFLUENCING_BOUNDS_WRITE);
		spotLight.setCapability(Light.ALLOW_STATE_WRITE);
		spotLight.setEnable(true);
		spotLight.setInfluencingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));

		Transform3D t3 = new Transform3D();
		Vector3f lPos2 = new Vector3f(0.0f, 0.0f, 2.5f);
		t3.set(lPos2);
		light2RadiusTrans = new TransformGroup(t3);
		light2RadiusTrans.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		light2RadiusTrans.addChild(spotLight);
		if (ADD_LIGHT_LOCATION_BOX)
			light2RadiusTrans.addChild(new Cube(0.05f, lColor2.x, lColor2.y, lColor2.z));

		TransformGroup l2RotTrans = new TransformGroup();
		l2RotTrans.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		l2RotTrans.addChild(light2RadiusTrans);

		Transform3D yAxis2 = new Transform3D();
		yAxis2.rotZ(Math.PI / 2f);
		Alpha rotor2Alpha = new Alpha(-1, Alpha.INCREASING_ENABLE, 0, 0, 7000, 0, 0, 0, 0, 0);
		RotationInterpolator rotator2 = new RotationInterpolator(rotor2Alpha, l2RotTrans, yAxis2, 0.0f,
				(float)Math.PI * 2.0f);
		rotator2.setSchedulingBounds(new BoundingSphere(new Point3d(0.0, 0.0, 0.0), Double.POSITIVE_INFINITY));
		l2RotTrans.addChild(rotator2);

		light2CenterTrans = new TransformGroup();//0,0,0 default
		light2CenterTrans.setCapability(TransformGroup.ALLOW_TRANSFORM_WRITE);
		light2CenterTrans.addChild(l2RotTrans);

		rootGroup.addChild(light2CenterTrans);

		rootGroup.addChild(spinTransformGroup);
		spinTransform = new SpinTransform(spinTransformGroup, 0.5);
		spinTransform.setEnable(false);
		rootGroup.addChild(spinTransform);

		rootTransformGroup.addChild(rootGroup);
		BranchGroup topBG = new BranchGroup();
		topBG.addChild(rootTransformGroup);
		topBG.addChild(simpleCameraHandler);
		simpleUniverse.addBranchGraph(topBG);

		simpleUniverse.getViewer().getView().setBackClipDistance(5000);

		simpleUniverse.getCanvas().getGLWindow().addKeyListener(new KeyHandler());
	}

	

	public static void clearTextureSource() {
		textureSource = null;
	}

	private void toggleSpin() {
		spin = !spin;
		System.out.println("spin: " + spin);
		if (spinTransform != null) {
			spinTransform.setEnable(spin);
		}
	}

	private void toggleAnimateModel() {
		animateModel = !animateModel;
		System.out.println("animateModel: " + animateModel);
		update();
	}

	private void toggleHavok() {
		showHavok = !showHavok;
		System.out.println("showHavok: " + showHavok);
		update();

		//FIXME: there should be a showoutlines api so that I can see or hide outline for everything generally
		// also show debug lines on particles on the same basis
		J3dNiParticleSystem.setSHOW_DEBUG_LINES(showHavok);
	}

	private void toggleVisual() {
		showVisual = !showVisual;
		System.out.println("showVisual: " + showVisual);
		update();
	}

	public void showNif(String filename, MeshSource meshSource) {
		showNif(filename, meshSource, textureSource);
	}

	public void showNif(String filename, MeshSource meshSource, TextureSource textureSource) {
		try {
			System.out.println("showNif: " + filename);
			simpleUniverse.getCanvas().getGLWindow().setTitle("Nif: " + filename);
			display(NifToJ3d.loadNif(filename, meshSource, textureSource));
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	/**
	 * show many in one window at the same time, for shader debug
	 * @param entries
	 * @param bsaMeshSource
	 */
	public void showNifs(List<ArchiveEntry> entries, BsaMeshSource bsaMeshSource) {
		try {
			for (ArchiveEntry entry : entries) {
				String fileName = ((Displayable)entry).getName();
				display(NifToJ3d.loadNif(fileName, meshSource, textureSource), false);
			}
		} catch (Exception e) {
			e.printStackTrace();
		}

	}

	private BranchGroup	hbg;

	private BranchGroup	vbg;

	private void update() {
		modelGroup.removeAllChildren();
		if (showHavok) {
			modelGroup.addChild(hbg);
		}
		if (showVisual) {
			modelGroup.addChild(vbg);
		}
	}

	private ArrayList<J3dNiSkinInstance>	allSkins;
	private NifJ3dSkeletonRoot				inputSkeleton;

	private void display(NifJ3dVisPhysRoot nif) {
		display(nif, true);
	}

	private void display(NifJ3dVisPhysRoot nif, boolean removePrior) {

		if (nif != null) {

			J3dNiAVObject havok = nif.getHavokRoot();

			// set up an animation thread
			if (nif.getVisualRoot().getJ3dNiControllerManager() != null && animateModel) {
				//note self cleaning uping
				ControllerInvokerThread controllerInvokerThread = new ControllerInvokerThread(
						nif.getVisualRoot().getName(), nif.getVisualRoot().getJ3dNiControllerManager(),
						havok.getJ3dNiControllerManager());
				controllerInvokerThread.start();
			}

			//TODO: should give each a wee transform left/right, if not removePrior
			if (removePrior)
				modelGroup.removeAllChildren();

			hbg = new BranchGroup();
			hbg.setCapability(BranchGroup.ALLOW_DETACH);
			if (havok != null) {
				hbg.addChild(havok);
			}

			if (showHavok) {
				modelGroup.addChild(hbg);
			}

			vbg = new BranchGroup();
			vbg.setCapability(BranchGroup.ALLOW_DETACH);
			vbg.setCapability(Node.ALLOW_BOUNDS_READ);

			// check for skins!
			if (NifJ3dSkeletonRoot.isSkeleton(nif.getNiToJ3dData())) {
				inputSkeleton = new NifJ3dSkeletonRoot(nif.getVisualRoot(), nif.getNiToJ3dData());
				// create skins from the skeleton and skin nif
				allSkins = J3dNiSkinInstance.createSkins(nif.getNiToJ3dData(), inputSkeleton);

				if (allSkins.size() > 0) {
					// add the skins to the scene
					for (J3dNiSkinInstance j3dNiSkinInstance : allSkins) {
						vbg.addChild(j3dNiSkinInstance);
					}

					PerFrameUpdateBehavior pub = new PerFrameUpdateBehavior(new CallBack() {
						@Override
						public void update() {
							// must be called to update the accum transform
							inputSkeleton.updateBones();
							for (J3dNiSkinInstance j3dNiSkinInstance : allSkins) {
								j3dNiSkinInstance.processSkinInstance();
							}
						}

					});
					vbg.addChild(inputSkeleton);
					vbg.addChild(pub);
				}
			} else {
				vbg.addChild(nif.getVisualRoot());
				//vbg.outputTraversal();
				vbg.compile();// oddly this does NOT get called automatically
			}

			if (showVisual) {
				modelGroup.addChild(vbg);
			}

			Bounds bounds = vbg.getBounds();
			simpleCameraHandler.viewBounds(bounds);

			float boundsWidth = 5;
			Point3d center = new Point3d();
			if (bounds instanceof BoundingSphere) {
				BoundingSphere boundingSphere = (BoundingSphere)bounds;
				boundingSphere.getCenter(center);
				// some time radius is -1 or a massive number, ignore those
				if (boundingSphere.getRadius() < 50000 && boundingSphere.getRadius() > 0) {
					boundsWidth = (float)(boundingSphere.getRadius());
				} else {
					boundsWidth = 5;
					System.out.println("boundingSphere.getRadius() " + boundingSphere.getRadius());
				}
			}

			// set the rotating light to be just bigger than the model, and centered on it
			Transform3D t = new Transform3D();
			Vector3f lPos = new Vector3f(center);
			t.set(lPos);
			light1CenterTrans.setTransform(t);//center

			t = new Transform3D();
			lPos = new Vector3f(0.0f, 0.0f, boundsWidth * 1.1f);
			t.set(lPos);
			light1RadiusTrans.setTransform(t);// outer

			t = new Transform3D();
			lPos = new Vector3f(center);
			t.set(lPos);
			light2CenterTrans.setTransform(t);//center
			t = new Transform3D();
			lPos = new Vector3f(0.0f, 0.0f, boundsWidth * 1.1f);
			t.set(lPos);
			light2RadiusTrans.setTransform(t);//outer

			// add a simple grid
			boundsWidth = boundsWidth < 10 ? 10 : boundsWidth;//min 20m across +10 and -10
			rootGroup.addChild(createGrid(boundsWidth, 10));

			spinTransform.setEnable(spin);

			//Particles are auto looping for now
			// if a j3dparticlesystem exists fire it off

			for (J3dNiAVObject j3dNiAVObject : nif.getNiToJ3dData().j3dNiAVObjectValues()) {
				if (j3dNiAVObject.getJ3dNiTimeController() != null
					&& j3dNiAVObject.getJ3dNiTimeController() instanceof J3dNiGeomMorpherController) {
					((J3dNiGeomMorpherController)j3dNiAVObject.getJ3dNiTimeController()).fireFrameName("Frame_1", true);
				}
			}
		} else {
			System.out.println("why you give display a null eh?");
		}

	}

	public void close() {
		Canvas3D c = simpleUniverse.getCanvas();
		c.removeNotify();
		c.getGLWindow().destroy();
	}
	
	/**
	 * 
	 * @param gridWidth gridWidth meters across half grid (half in + and half in -)
	 * @param gridLinesCount gridLinesCount both in positive and negative so total lines is *2+1
	 * @return BranchGroup with a lovely grid on it
	 */
	private static BranchGroup createGrid(float gridWidth, int gridLinesCount) {

		float lineGap = gridWidth / gridLinesCount; //(notice gridLinesCount is +- but gridWidth is used +- as well)

		Shape3D grid = new Shape3D();
		Color3f color = new Color3f(0.5f, 0.5f, 0.5f);
		Appearance app = new SimpleShaderAppearance(color);
		grid.setAppearance(app);

		int linesCount = gridLinesCount * 2; // skipped 0,0 
		int vertexCount = linesCount * 2 * 2; //linesCount in x then linesCount in z, by pairs
		float[] coord = new float[vertexCount * 3];
		float[] colors = new float[vertexCount * 4];

		//not indexed notice
		int vertexFormat = GeometryArray.COORDINATES | GeometryArray.COLOR_4 | GeometryArray.BY_REFERENCE;
		LineArray gridGeometryArray = new LineArray(vertexCount, vertexFormat);

		int idx = 0;
		for (int x = -gridLinesCount; x <= gridLinesCount; x++) {
			if (x != 0) {
				coord[idx++] = x * lineGap;
				coord[idx++] = 0;//y
				coord[idx++] = -gridWidth;
				coord[idx++] = x * lineGap;
				coord[idx++] = 0;//y
				coord[idx++] = gridWidth;
			}

		}
		for (int z = -gridLinesCount; z <= gridLinesCount; z++) {
			if (z != 0) {
				coord[idx++] = -gridWidth;
				coord[idx++] = 0;//y
				coord[idx++] = z * lineGap;
				coord[idx++] = gridWidth;
				coord[idx++] = 0;//y
				coord[idx++] = z * lineGap;
			}
		}

		gridGeometryArray.setCoordRefFloat(coord);
		gridGeometryArray.setColorRefFloat(colors);

		grid.setGeometry(gridGeometryArray);

		BranchGroup bg = new BranchGroup();
		bg.addChild(grid);

		//X line
		grid = new Shape3D();
		color = new Color3f(0.0f, 1.0f, 0.0f);
		app = new SimpleShaderAppearance(color);
		grid.setAppearance(app);

		linesCount = 1; // skipped 0,0 
		vertexCount = 2;
		coord = new float[vertexCount * 3];
		colors = new float[vertexCount * 4];

		//not indexed notice
		vertexFormat = GeometryArray.COORDINATES | GeometryArray.COLOR_4 | GeometryArray.BY_REFERENCE;
		gridGeometryArray = new LineArray(vertexCount, vertexFormat);

		idx = 0;
		int x = 0;
		coord[idx++] = x * lineGap;
		coord[idx++] = 0;//y
		coord[idx++] = -gridWidth;
		coord[idx++] = x * lineGap;
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth;

		gridGeometryArray.setCoordRefFloat(coord);
		gridGeometryArray.setColorRefFloat(colors);

		grid.setGeometry(gridGeometryArray);

		bg.addChild(grid);

		//Z line
		grid = new Shape3D();
		color = new Color3f(1.0f, 0.0f, 0.0f);
		app = new SimpleShaderAppearance(color);
		grid.setAppearance(app);

		linesCount = 1; // skipped 0,0 
		vertexCount = 2;
		coord = new float[vertexCount * 3];
		colors = new float[vertexCount * 4];

		//not indexed notice
		vertexFormat = GeometryArray.COORDINATES | GeometryArray.COLOR_4 | GeometryArray.BY_REFERENCE;
		gridGeometryArray = new LineArray(vertexCount, vertexFormat);

		idx = 0;
		int z = 0;
		coord[idx++] = -gridWidth;
		coord[idx++] = 0;//y
		coord[idx++] = z * lineGap;
		coord[idx++] = gridWidth;
		coord[idx++] = 0;//y
		coord[idx++] = z * lineGap;

		gridGeometryArray.setCoordRefFloat(coord);
		gridGeometryArray.setColorRefFloat(colors);

		grid.setGeometry(gridGeometryArray);

		bg.addChild(grid);

		return bg;
	}

	private class KeyHandler extends KeyAdapter {

		public KeyHandler() {
			//System.out.println("Space toggle cycle through files");
			System.out.println("H toggle havok display");
			System.out.println("L toggle visual display");
			System.out.println("J toggle spin");
			System.out.println("K toggle animate model");
			System.out.println("P toggle background color");
			System.out.println("1 toggle ambient light");
			System.out.println("2 toggle directional light");
			System.out.println("3 toggle pointLight(blueish) light");
			System.out.println("4 toggle spotLight(greenish) light");
			System.out.println("5 toggle bounds of nif");
		}

		@Override
		public void keyPressed(KeyEvent e) {

			//if (e.getKeyCode() == KeyEvent.VK_SPACE) {
			//	toggleCycling();
			//} else 

			if (e.getKeyCode() == KeyEvent.VK_H) {
				toggleHavok();
			} else if (e.getKeyCode() == KeyEvent.VK_J) {
				toggleSpin();
			} else if (e.getKeyCode() == KeyEvent.VK_K) {
				toggleAnimateModel();
			} else if (e.getKeyCode() == KeyEvent.VK_L) {
				toggleVisual();
			} else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
				simpleUniverse.getCanvas().removeNotify();
			} else if (e.getKeyCode() == KeyEvent.VK_1) {
				ambLight.setEnable(!ambLight.getEnable());
				System.out.println("ambLight " + ambLight.getEnable());
			} else if (e.getKeyCode() == KeyEvent.VK_2) {
				dirLight.setEnable(!dirLight.getEnable());
				System.out.println("dirLight " + dirLight.getEnable());
			} else if (e.getKeyCode() == KeyEvent.VK_3) {
				pointLight.setEnable(!pointLight.getEnable());
				System.out.println("pointLight(blueish) " + pointLight.getEnable());
			} else if (e.getKeyCode() == KeyEvent.VK_4) {
				spotLight.setEnable(!spotLight.getEnable());
				System.out.println("spotLight(greenish) " + spotLight.getEnable());
			} else if (e.getKeyCode() == KeyEvent.VK_5) {
				//TODO: shows bounds of nif
				System.out.println("TODO: shows bounds of nif");
			}

		}
	}
}