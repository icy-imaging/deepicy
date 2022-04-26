package org.bioimageanalysis.icy.deepicy.model.bioimageio;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.DoubleBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.HashMap;


/**
 * Class that converts each of the particular output arrays produced by the BioEngine
 * server into readable buffers with their corresponding shape and data type.
 * The produced object can be used to create an image easily.
 * 
 * @author Carlos Javier García López de Haro
 */
public class BioEngineOutputArray {
	/**
	 * Name of the output image array
	 */
	private String name;
	/**
	 * Array containing the shape of the output array
	 */
	private int[] shape;
	/**
	 * String containing the data type of the array.
	 * Look at TODO to see data types supported
	 */
	private String dtype;
	/**
	 * Key in the output Map corresponding to the array information.
	 * This array information is provided as an array of bytes.
	 */
	private static String dataKey = "_rvalue";
	/**
	 * Key in the output Map corresponding to the array shape.
	 */
	private static String shapeKey = "_rshape";
	/**
	 * Key in the output Map corresponding to the array data type.
	 */
	private static String dTypeKey = "_rdtype";
	/**
	 * Key for the float32 data type
	 */
	private static String float32Key = "float32";
	/**
	 * Key for the int32 data type
	 */
	private static String int32Key = "int32";
	/**
	 * Key for the float64 data type
	 */
	private static String floa64Key = "float64";
	/**
	 * Key for the uint16 data type
	 */
	private static String uint16Key = "uint16";
	/**
	 * Key for the int16 data type
	 */
	private static String int16Key = "int16";
	/**
	 * Key for the uint8 data type
	 */
	private static String uint8Key = "uint8";
	/**
	 * Key for the int8 data type
	 */
	private static String int8Key = "int8";
	/**
	 * Buffer containing the data of the output array of the BioEngine
	 */
	private Buffer dataBuffer;
	
	/** TODO add possibility of having parameters
	 * TODO we need the shape of the array too
	 * Manage ouputs from the BioEngine to be able to be handled by a common
	 * Java consumer
	 * @param name
	 * 	Name of the output
	 * @param outputMap
	 * 	Map containing the data produced by the BioEngine for a particular output
	 * @throws IllegalArgumentException if the data type of the array is not supported
	 */
	private BioEngineOutputArray(String name, HashMap<String, Object> outputMap) throws IllegalArgumentException {
		setName(name);
		setShape(outputMap.get(shapeKey));
		setDType((String) outputMap.get(dTypeKey));
		setArray(outputMap.get(dataKey));
	}
	
	/**
	 * Create an array from the bytes received by the BioEngine and using the corresponding shape
	 * and data types
	 * @param byteArray
	 * 	the  byte array that contains the array data
	 * @throws IllegalArgumentException if the data type of the array is not supported
	 */
	private void setArray(Object byteArrayObject) throws IllegalArgumentException {
		byte[] byteArray = null;;
		try {
			byteArray = getByteArray(byteArrayObject);
		} catch (Exception ex) {
			throw new IllegalArgumentException("Error retrieving information from the BioEngine output '" + this.name + "'.\n"
					+ "The array data is not correctly defined and cannot be read, it should be either a byte array or List of bytes.");
		}
		
		if (this.dtype.equals(floa64Key)) {
			this.dataBuffer = convertIntoSignedFloat64(byteArray);
		} else if (this.dtype.equals(float32Key)) {
			this.dataBuffer = convertIntoSignedFloat32(byteArray);
		} else if (this.dtype.equals(int32Key)) {
			this.dataBuffer = convertIntoSignedInt32(byteArray);
		} else if (this.dtype.equals(int16Key)) {
			this.dataBuffer = convertIntoSignedShort16(byteArray);
		} else if (this.dtype.equals(uint16Key)) {
			this.dataBuffer = convertIntoUnignedIn16(byteArray);
		} else if (this.dtype.equals(int8Key)) {
			this.dataBuffer = convertIntoSignedInt8(byteArray);
		} else if (this.dtype.equals(uint8Key)) {
			this.dataBuffer = convertIntoUnignedInt8(byteArray);
		} else {
			throw new IllegalArgumentException("Output array '" + this.name +"' could not be retrieved.\n"
					+ "Its corresponding data type '" + this.dtype + "' is not supported yet.");
		}
	}
	
	/**
	 * Retrieve the buffer containing the data of the output array produced
	 * by the BioEngine
	 * @return the buffer with the output array
	 */
	public Buffer getArray() {
		return this.dataBuffer;
	}
	
	/**
	 * Converts byte array into a signed integer 16 bit array stored in 
	 * a buffer.
	 * @param arr
	 * 	the byte array
	 * @return a integer 16 buffer containing the wanted data
	 */
	public static ShortBuffer convertIntoSignedShort16(byte[] arr) {
		return ByteBuffer.wrap(arr).asShortBuffer();
	}
	
	/**
	 * Converts byte array into a signed integer 32 bit array stored in 
	 * a buffer.
	 * @param arr
	 * 	the byte array
	 * @return a int buffer containing the wanted data
	 */
	public static IntBuffer convertIntoSignedInt32(byte[] arr) {
		int[] int32 = new int[arr.length / 4];
		for ( int i = 0; i < arr.length / 4; i ++) {
			byte[] intArr = new byte[4];
			intArr[0] = arr[i * 4];
			intArr[1] = arr[i * 4 + 1];
			intArr[2] = arr[i * 4 + 2];
			intArr[3] = arr[i * 4 + 3];
			int32[i] = ByteBuffer.wrap(intArr).order(ByteOrder.LITTLE_ENDIAN).getInt();
		}
		return IntBuffer.wrap(int32);
	}
	
	/**
	 * Converts byte array into a unsigned integer 16 bit array stored in 
	 * a buffer.
	 *  However, as this data type does not exist in Java, the values are stored
	 * in an int32 array containing the values that would correspond to
	 * an uin16 array
	 * @param arr
	 * 	the byte array
	 * @return an int buffer containing the wanted data
	 */
	public static IntBuffer convertIntoUnignedIn16(byte[] arr) {
		int[] uint16 = new int[arr.length / 2];
		for ( int i = 0; i < arr.length / 2; i ++) {
			byte[] shortArr = new byte[2];
			shortArr[0] = arr[i * 2];
			shortArr[1] = arr[i * 2 + 1];
			uint16[i] = (int)(
			        (int)(shortArr[1] & 0xff) << 8  |
			        (int)(shortArr[0] & 0xff)
			         );
		}
		return IntBuffer.wrap(uint16);
	}
	
	/**
	 * Converts byte array into a signed integer 8 bit array stored in 
	 * a buffer. 
	 * However, as this data type does not exist in Java, the values are stored
	 * in an int32 array containing the values that would correspond to
	 * an int8 array
	 * @param arr
	 * @param arr
	 * 	the byte array
	 * @return an int buffer containing the wanted data
	 */
	public static IntBuffer convertIntoSignedInt8(byte[] arr) {
		return ByteBuffer.wrap(arr).asIntBuffer();
	}
	
	/**
	 * Converts byte array into an unsigned integer 8 bit array stored in 
	 * a buffer. However, as this data type does not exist in Java, the values are stored
	 * in an int32 array containing the values that would correspond to
	 * an uint8 array
	 * @param arr
	 * @param arr
	 * 	the byte array
	 * @return an int buffer containing the wanted data
	 */
	public static IntBuffer convertIntoUnignedInt8(byte[] arr) {
		int[] uint8 = new int[arr.length];
		for (int i = 0; i < arr.length; i ++) {
			uint8[i] = arr[i] & 0xff;
		}
		return IntBuffer.wrap(uint8);
	}
	
	/**
	 * Converts byte array into a signed float 32 bit array stored in 
	 * a buffer.
	 * @param arr
	 * 	the byte array
	 * @return a float buffer containing the wanted data
	 */
	public static FloatBuffer convertIntoSignedFloat32(byte[] arr) {
		float[] float32 = new float[arr.length / 4];
		for ( int i = 0; i < arr.length / 4; i ++) {
			byte[] floatArr = new byte[4];
			floatArr[0] = arr[i * 4];
			floatArr[1] = arr[i * 4 + 1];
			floatArr[2] = arr[i * 4 + 2];
			floatArr[3] = arr[i * 4 + 3];
			float32[i] = ByteBuffer.wrap(floatArr).order(ByteOrder.LITTLE_ENDIAN).getFloat();
		}
		return FloatBuffer.wrap(float32);
	}
	
	/**
	 * Converts byte array into a signed float 64 bit array stored in 
	 * a buffer.
	 * @param arr
	 * 	the byte array
	 * @return a double buffer containing the wanted data
	 */
	public static DoubleBuffer convertIntoSignedFloat64(byte[] arr) {
		double[] dd = new double[arr.length / 8];
		for ( int i = 0; i < arr.length / 8; i ++) {
			byte[] doubleArr = new byte[8];
			doubleArr[0] = arr[i * 8];
			doubleArr[1] = arr[i * 8 + 1];
			doubleArr[2] = arr[i * 8 + 2];
			doubleArr[3] = arr[i * 8 + 3];
			doubleArr[4] = arr[i * 8 + 4];
			doubleArr[5] = arr[i * 8 + 5];
			doubleArr[6] = arr[i * 8 + 6];
			doubleArr[7] = arr[i * 8 + 7];
			dd[i] = ByteBuffer.wrap(doubleArr).order(ByteOrder.LITTLE_ENDIAN).getDouble();
		}
		return DoubleBuffer.wrap(dd);
	}
	
	/**
	 * Creates a BioEngine output array in a readable way for Java consumers
	 * @param name
	 * 	name of the output
	 * @param outputMap
	 * 	Map containing the information about the output
	 * @return an object with ordered information about the output that can be managed
	 * 	by the consumer software
	 * @throws IllegalArgumentException if the data type of the array is not supported
	 */
	public static BioEngineOutputArray buildOutput(String name, HashMap<String, Object> outputMap) throws IllegalArgumentException {
		return new BioEngineOutputArray(name, outputMap);
	}
	
	/**
	 * Sets the data type of the array
	 * @param dtype
	 * 	 the data type
	 */
	private void setDType(String dtype) {
		this.dtype = dtype;
	}
	
	/**
	 * Gets the data type of the array
	 * @return the data type of the array
	 */
	public String getDType() {
		return this.dtype;
	}
	
	/**
	 * Sets the shape of the array
	 * @param shape
	 * 	the shape of the array
	 * @throws IllegalArgumentException if the shape object does not correspond to an array
	 */
	private void setShape(Object shape) throws IllegalArgumentException{
		try {
			this.shape = getIntArray(shape);
		} catch (Exception ex) {
			throw new IllegalArgumentException("Error retrieving information from the BioEngine output '" + this.name + "'.\n"
					+ "The shape is not correctly defined, it should be either an int array or ArrayList<Integer>.");
		}
	}
	
	/**
	 * Gets the shape of the array
	 * @return the shape of the array
	 */
	public int[] getShape() {
		return this.shape;
	}
	
	/**
	 * Sets the name of the array
	 * @param name
	 * 	the name of the array
	 */
	private void setName(String name) {
		this.name = name;
	}
	
	/**
	 * Gets the name of the array
	 * @return the name of the array
	 */
	public String getName() {
		return this.name;
	}
	
	/**
	 * Casts an int array in an object that contains an int array
	 * @param shape
	 * 	the object containing teh int array
	 * @return teh int array
	 * @throws Exception if it was impossible to cast the array from the object
	 */
	public static int[] getIntArray(Object shape) throws Exception {
		int[] shapeArr = null;
		if (shape != null && shape instanceof ArrayList<?>) {
			ArrayList<Integer> ll = (ArrayList<Integer>) shape;
			shapeArr = new int [ll.size()];
			for (int c = 0; c < ll.size(); c ++)
				shapeArr[c] = ll.get(c);			
		} else if (shape != null){
			shapeArr = (int[]) shape;
		} else {
			throw new Exception();
		}
		return shapeArr;
	}
	
	/**
	 * Casts a byte array in an object that contains a byte array
	 * @param listArr
	 * 	the object containing the byte array
	 * @return the byte array
	 * @throws Exception if it was impossible to cast the array from the object
	 */
	public static byte[] getByteArray(Object listArr) throws Exception {
		byte[] arr = null;
		if (listArr != null && listArr instanceof ArrayList<?>) {
			ArrayList<?> ll = (ArrayList<?>) listArr;
			arr = new byte[ll.size()];
			for (byte c = 0; c < ll.size(); c ++)
				arr[c] = (byte) ll.get(c);			
		} else if (listArr != null){
			arr = (byte[]) listArr;
		} else {
			throw new Exception();
		}
		return arr;
	}
}
