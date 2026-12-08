package nif.gui.util;

import org.jogamp.java3d.Appearance;
import org.jogamp.java3d.BranchGroup;
import org.jogamp.java3d.GeometryArray;
import org.jogamp.java3d.LineArray;
import org.jogamp.java3d.Shape3D;
import org.jogamp.java3d.utils.shader.SimpleShaderAppearance;
import org.jogamp.vecmath.Color3f;

public class XZGrid {
	/**
	 * params 10 and 10 will give a 20m wide grid centered at 0,0 with 21 lines and 20 gaps
	 * each gap will be 1 meter wide and a line will run through -10x,0x,+10x
	 * @param gridWidth gridWidth meters across half grid (half in + and half in -)
	 * @param gridLinesCount gridLinesCount both in positive and negative so total lines is *2+1
	 * @return BranchGroup with a lovely grid on it
	 */
	public static BranchGroup createGrid(float gridWidth, int gridLinesCount) {

		float lineGap = gridWidth / gridLinesCount; //(notice gridLinesCount is both +- but gridWidth is used +- as well)

		Shape3D grid = new Shape3D();
		Color3f color = new Color3f(0.5f, 0.5f, 0.5f);//TODO: these should be semi transaprent line, but that's shader appearance work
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

		//Z line, blue, because xyz = rgb so z=b (In nif this is y=g)
		grid = new Shape3D();
		color = new Color3f(0.0f, 0.0f, 1.0f);
		app = new SimpleShaderAppearance(color);
		grid.setAppearance(app);

		linesCount = 7;
		vertexCount = linesCount * 2;
		coord = new float[vertexCount * 3];
		colors = new float[vertexCount * 4];

		//not indexed notice
		vertexFormat = GeometryArray.COORDINATES | GeometryArray.COLOR_4 | GeometryArray.BY_REFERENCE;
		gridGeometryArray = new LineArray(vertexCount, vertexFormat);

		idx = 0;
		// main Z line, blue ( line at X==0 means along Z)
		coord[idx++] = 0;//x
		coord[idx++] = 0;//y
		coord[idx++] = -gridWidth;
		coord[idx++] = 0;//
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth;

		float symbolSize = (lineGap / 2f);
		// + line1
		coord[idx++] = 0;//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 1);//z
		coord[idx++] = 0;//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 2);//z

		// + line2
		coord[idx++] = (symbolSize * 0.5f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 1.5f);//z
		coord[idx++] = -(symbolSize * 0.5f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 1.5f);//z

		// - line1
		coord[idx++] = 0;//x
		coord[idx++] = 0;//y
		coord[idx++] = -gridWidth - (symbolSize * 1);//z
		coord[idx++] = 0;//x
		coord[idx++] = 0;//y
		coord[idx++] = -gridWidth - (symbolSize * 2);//z

		// "z" line1
		coord[idx++] = (symbolSize * 0.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 2.75f);//z
		coord[idx++] = -(symbolSize * 0.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 2.75f);//z

		// "z" line2
		coord[idx++] = (symbolSize * 0.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 3.25f);//z
		coord[idx++] = -(symbolSize * 0.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 3.25f);//z

		// "z" line3
		coord[idx++] = (symbolSize * 0.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 2.75f);//z
		coord[idx++] = -(symbolSize * 0.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = gridWidth + (symbolSize * 3.25f);//z

		gridGeometryArray.setCoordRefFloat(coord);
		gridGeometryArray.setColorRefFloat(colors);

		grid.setGeometry(gridGeometryArray);

		bg.addChild(grid);

		//main X line, red
		grid = new Shape3D();
		color = new Color3f(1.0f, 0.0f, 0.0f);
		app = new SimpleShaderAppearance(color);
		grid.setAppearance(app);

		linesCount = 6;
		vertexCount = linesCount * 2;
		coord = new float[vertexCount * 3];
		colors = new float[vertexCount * 4];

		//not indexed notice
		vertexFormat = GeometryArray.COORDINATES | GeometryArray.COLOR_4 | GeometryArray.BY_REFERENCE;
		gridGeometryArray = new LineArray(vertexCount, vertexFormat);

		idx = 0;
		// main X line, red ( line at Z==0 means along X)
		coord[idx++] = -gridWidth;
		coord[idx++] = 0;//y
		coord[idx++] = 0;//z
		coord[idx++] = gridWidth;
		coord[idx++] = 0;//y
		coord[idx++] = 0;//z

		// + line1
		coord[idx++] = gridWidth + (symbolSize * 1);//x
		coord[idx++] = 0;//y
		coord[idx++] = 0;//z
		coord[idx++] = gridWidth + (symbolSize * 2);//x
		coord[idx++] = 0;//y
		coord[idx++] = 0;//z

		// + line2
		coord[idx++] = gridWidth + (symbolSize * 1.5f);//x
		coord[idx++] = 0;//y
		coord[idx++] = (symbolSize * 0.5f);//z
		coord[idx++] = gridWidth + (symbolSize * 1.5f);//x
		coord[idx++] = 0;//y
		coord[idx++] = -(symbolSize * 0.5f);//z

		// - line1
		coord[idx++] = -gridWidth - (symbolSize * 1);//x
		coord[idx++] = 0;//y
		coord[idx++] = 0;//z
		coord[idx++] = -gridWidth - (symbolSize * 2);//x
		coord[idx++] = 0;//y
		coord[idx++] = 0;//z

		// "x" line1
		coord[idx++] = gridWidth + (symbolSize * 3.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = (symbolSize * 0.25f);//z
		coord[idx++] = gridWidth + (symbolSize * 2.75f);//x
		coord[idx++] = 0;//y
		coord[idx++] = -(symbolSize * 0.25f);//z

		// "x" line2
		coord[idx++] = gridWidth + (symbolSize * 2.75f);//x
		coord[idx++] = 0;//y
		coord[idx++] = (symbolSize * 0.25f);//z
		coord[idx++] = gridWidth + (symbolSize * 3.25f);//x
		coord[idx++] = 0;//y
		coord[idx++] = -(symbolSize * 0.25f);//z

		gridGeometryArray.setCoordRefFloat(coord);
		gridGeometryArray.setColorRefFloat(colors);

		grid.setGeometry(gridGeometryArray);

		bg.addChild(grid);

		//main Y line, green, very small, just for reminder
		grid = new Shape3D();
		color = new Color3f(0.0f, 1.0f, 0.0f);
		app = new SimpleShaderAppearance(color);
		grid.setAppearance(app);

		linesCount = 4;
		vertexCount = linesCount * 2;
		coord = new float[vertexCount * 3];
		colors = new float[vertexCount * 4];

		//not indexed notice
		vertexFormat = GeometryArray.COORDINATES | GeometryArray.COLOR_4 | GeometryArray.BY_REFERENCE;
		gridGeometryArray = new LineArray(vertexCount, vertexFormat);

		idx = 0;
		gridWidth = gridWidth / 40f;
		symbolSize = symbolSize / 5f;
		// main Y line, green, very small, just for reminder 
		coord[idx++] = 0;
		coord[idx++] = -gridWidth;//y
		coord[idx++] = 0;//z
		coord[idx++] = 0;
		coord[idx++] = gridWidth;//y
		coord[idx++] = 0;//z

		// + line1
		coord[idx++] = 0;//x
		coord[idx++] = gridWidth + (symbolSize * 1);//y
		coord[idx++] = 0;//z
		coord[idx++] = 0;//x
		coord[idx++] = gridWidth + (symbolSize * 2);//y
		coord[idx++] = 0;//z

		// + line2
		coord[idx++] = 0;//x
		coord[idx++] = gridWidth + (symbolSize * 1.5f);//y
		coord[idx++] = (symbolSize * 0.5f);//z
		coord[idx++] = 0;//x
		coord[idx++] = gridWidth + (symbolSize * 1.5f);//y
		coord[idx++] = -(symbolSize * 0.5f);//z

		// - line1
		coord[idx++] = 0;//x
		coord[idx++] = -gridWidth - (symbolSize * 1);//y
		coord[idx++] = 0;//z
		coord[idx++] = 0;//x
		coord[idx++] = -gridWidth - (symbolSize * 2);//y
		coord[idx++] = 0;//z

		gridGeometryArray.setCoordRefFloat(coord);
		gridGeometryArray.setColorRefFloat(colors);

		grid.setGeometry(gridGeometryArray);

		bg.addChild(grid);

		return bg;
	}
}
