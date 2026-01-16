package ru.vsu.cs.io;

import ru.vsu.cs.geometry.Model;
import ru.vsu.cs.geometry.Polygon;
import ru.vsu.cs.math.Vector2f;
import ru.vsu.cs.math.Vector3f;
import ru.vsu.cs.geometry.TriangulatedModel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Scanner;

public class ObjReader {

	private static final String OBJ_VERTEX_TOKEN = "v";
	private static final String OBJ_TEXTURE_TOKEN = "vt";
	private static final String OBJ_NORMAL_TOKEN = "vn";
	private static final String OBJ_FACE_TOKEN = "f";

	public static Model read(String fileContent) {
		Model result = new Model();

		int lineInd = 0;
		Scanner scanner = new Scanner(fileContent);
		while (scanner.hasNextLine()) {
			final String line = scanner.nextLine();
			ArrayList<String> wordsInLine = new ArrayList<String>(Arrays.asList(line.split("\\s+")));
			if (wordsInLine.isEmpty()) {
				continue;
			}

			final String token = wordsInLine.get(0);
			wordsInLine.remove(0);

			++lineInd;
			switch (token) {
				case OBJ_VERTEX_TOKEN -> result.vertices.add(parseVertex(wordsInLine, lineInd));
				case OBJ_TEXTURE_TOKEN -> result.textureVertices.add(parseTextureVertex(wordsInLine, lineInd));
				case OBJ_NORMAL_TOKEN -> result.normals.add(parseNormal(wordsInLine, lineInd));
				case OBJ_FACE_TOKEN -> result.polygons.add(parseFace(wordsInLine, lineInd));
				default -> {}
			}
		}

		return result;
	}

	public static Model readAndTriangulate(String fileContent) {
		Model model = read(fileContent);
		return new TriangulatedModel(model);
	}


	public static Vector3f parseVertex(final ArrayList<String> wordsInLineWithoutToken, int lineInd) {
		try {
			if (wordsInLineWithoutToken.size() > 3) {
				throw new ObjReaderException("Too many vertex arguments. Expected 3, got " + wordsInLineWithoutToken.size(), lineInd);
			}

			return new Vector3f(new float[]{
					Float.parseFloat(wordsInLineWithoutToken.get(0).replace(',', '.')),  // ДОБАВЛЕНО replace
					Float.parseFloat(wordsInLineWithoutToken.get(1).replace(',', '.')),  // ДОБАВЛЕНО replace
					Float.parseFloat(wordsInLineWithoutToken.get(2).replace(',', '.'))   // ДОБАВЛЕНО replace
			});

		} catch(NumberFormatException e) {
			throw new ObjReaderException("Failed to parse float value.", lineInd);

		} catch(IndexOutOfBoundsException e) {
			throw new ObjReaderException("Too few vertex arguments.", lineInd);
		}
	}

	protected static Vector2f parseTextureVertex(final ArrayList<String> wordsInLineWithoutToken, int lineInd) {
		try {
			int count = wordsInLineWithoutToken.size();

			if (count < 2) {
				throw new ObjReaderException("Too few texture vertex arguments. Expected at least 2, got " + count, lineInd);
			}
			if (count > 3) {
				throw new ObjReaderException("Too many texture vertex arguments. Expected 2 or 3, got " + count, lineInd);
			}

			float u = Float.parseFloat(wordsInLineWithoutToken.get(0).replace(',', '.'));
			float v = Float.parseFloat(wordsInLineWithoutToken.get(1).replace(',', '.'));



			return new Vector2f(new float[]{u, v});

		} catch(NumberFormatException e) {
			throw new ObjReaderException("Failed to parse float value.", lineInd);
		} catch(IndexOutOfBoundsException e) {
			throw new ObjReaderException("Too few texture vertex arguments.", lineInd);
		}
	}

	protected static Vector3f parseNormal(final ArrayList<String> wordsInLineWithoutToken, int lineInd) {
		try {
			if (wordsInLineWithoutToken.size() > 3) {
				throw new ObjReaderException("Too many normal arguments. Expected 3, got " + wordsInLineWithoutToken.size(), lineInd);
			}

			return new Vector3f(new float[]{
					Float.parseFloat(wordsInLineWithoutToken.get(0).replace(',', '.')),  // ДОБАВЛЕНО replace
					Float.parseFloat(wordsInLineWithoutToken.get(1).replace(',', '.')),  // ДОБАВЛЕНО replace
					Float.parseFloat(wordsInLineWithoutToken.get(2).replace(',', '.'))   // ДОБАВЛЕНО replace
			});

		} catch(NumberFormatException e) {
			throw new ObjReaderException("Failed to parse float value.", lineInd);

		} catch(IndexOutOfBoundsException e) {
			throw new ObjReaderException("Too few normal arguments.", lineInd);
		}
	}

	protected static Polygon parseFace(final ArrayList<String> wordsInLineWithoutToken, int lineInd) {
		ArrayList<Integer> onePolygonVertexIndices = new ArrayList<Integer>();
		ArrayList<Integer> onePolygonTextureVertexIndices = new ArrayList<Integer>();
		ArrayList<Integer> onePolygonNormalIndices = new ArrayList<Integer>();

		for (String s : wordsInLineWithoutToken) {
			parseFaceWord(s, onePolygonVertexIndices, onePolygonTextureVertexIndices, onePolygonNormalIndices, lineInd);
		}

		Polygon result = new Polygon();
		result.setVertexIndices(onePolygonVertexIndices);
		result.setTextureVertexIndices(onePolygonTextureVertexIndices);
		result.setNormalIndices(onePolygonNormalIndices);
		return result;
	}

	protected static void parseFaceWord(
			String wordInLine,
			ArrayList<Integer> onePolygonVertexIndices,
			ArrayList<Integer> onePolygonTextureVertexIndices,
			ArrayList<Integer> onePolygonNormalIndices,
			int lineInd) {
		try {
			String[] wordIndices = wordInLine.split("/");
			switch (wordIndices.length) {
				case 1 -> {
					onePolygonVertexIndices.add(Integer.parseInt(wordIndices[0]) - 1);
				}
				case 2 -> {
					onePolygonVertexIndices.add(Integer.parseInt(wordIndices[0]) - 1);
					onePolygonTextureVertexIndices.add(Integer.parseInt(wordIndices[1]) - 1);
				}
				case 3 -> {
					onePolygonVertexIndices.add(Integer.parseInt(wordIndices[0]) - 1);
					onePolygonNormalIndices.add(Integer.parseInt(wordIndices[2]) - 1);
					if (!wordIndices[1].equals("")) {
						onePolygonTextureVertexIndices.add(Integer.parseInt(wordIndices[1]) - 1);
					}
				}
				default -> {
					throw new ObjReaderException("Invalid element size.", lineInd);
				}
			}

		} catch(NumberFormatException e) {
			throw new ObjReaderException("Failed to parse int value.", lineInd);

		} catch(IndexOutOfBoundsException e) {
			throw new ObjReaderException("Too few arguments.", lineInd);
		}
	}
}