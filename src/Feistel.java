/**
 * The Feistel class holds all the functions that are used to implement the
 * Feistel network cipher-algorithm and uses cipher block chaining.
 * <p>
 * Happy cow says: "Muuuuuuu.."
 *
 * @author Ben Sabah.
 */
public class Feistel {

    private static final int KEY_SIZE = 56;
    static byte[] key = new byte[KEY_SIZE]; // The Master 56-bit key.
    /**
     * This table specifies the input permutation of a 64-bit block. it
     * re-assign the bits in the order of the table below in the following
     * fashion: the first bit of the output is taken from the 58th bit of the
     * input; the second bit from the 50th bit, and so on. This information is
     * taken from http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] IP = {58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4, 62, 54, 46, 38, 30, 22,
            14, 6, 64, 56, 48, 40, 32, 24, 16, 8, 57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3, 61, 53,
            45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7};
    /**
     * The final permutation is the inverse of the initial permutation (IP); the
     * table is interpreted similarly to as the IP. taken from
     * http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] IPinverse = {40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31, 38, 6, 46, 14, 54,
            22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29, 36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
            34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25};
    /**
     * The expansion permutation for the f function taken from
     * http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] E = {9, 8, 9, 10, 11, 12, 13, 20, 21, 20, 21, 22, 23, 24, 25, 24, 25, 26, 27, 12, 13, 14, 15,
            16, 17, 16, 17, 32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 18, 19, 28, 29, 28, 29, 30, 31, 32, 1};
    /**
     * The P permutation shuffles the bits of a 32-bit half-block. taken from
     * http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] P = {16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10, 2, 8, 24, 14, 32, 27, 3, 9,
            19, 13, 30, 6, 22, 11, 4, 25};
    /**
     * This PC1 permutation selects 56 bits from the 64-bit master key, the
     * eight remaining bits (8, 16, 24, 32, 40, 48, 56, 64) were specified for
     * use as parity bits. taken from
     * http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] PC1 = {57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18, 10, 2, 59, 51, 43, 35, 27, 19,
            11, 3, 60, 52, 44, 36, 63, 55, 47, 39, 31, 23, 15, 7, 62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37, 29,
            21, 13, 5, 28, 20, 12, 4};
    /**
     * This permutation selects the 48-bit sub-key for each round of the 16
     * rounds from the 56-bit key-schedule state. taken from
     * http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] PC2 = {14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10, 23, 19, 12, 4, 26, 8, 16, 7, 27, 20, 13,
            2, 41, 52, 31, 37, 47, 55, 30, 40, 51, 45, 33, 48, 44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32};
    /**
     * This vector determine how many 'ticks' each half of the sub-key will
     * rotated left.taken from
     * http://en.wikipedia.org/wiki/DES_supplementary_material
     */
    private static int[] keyShift = {1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1};
    /**
     * This array adds a fixed number to every 3 bit that will later be
     * modulo'ed with 3 in-order to determine which of the 3 bit segment to
     * remove, and the 2 other bits to will be switched
     */
    private static int[] additionTable = {1, 2, 1, 0, 2, 1, 1, 2, 2, 0, 1, 0, 2, 0, 1, 2};

    /**
     * The function after mixing in the sub-key, the block is divided into
     * sixteen 3-bit pieces. Each segment is added with a fixed number from the
     * <code>additionTable</code> then we modulo the number with 3, to determine
     * which of the 3 bit segment to remove, while we swap (twist) the 2 other
     * bits the result is a non-linear, 48 to 32 bit narrowed byte array.
     */
    private static byte[] twistBox(byte[] input) {
        byte[] result = new byte[4];

        // Splitting the array into 16 parts (bytes).
        byte[] threeBitsPieces = CoreUtils.splitBytes(input, 16);

        int whichBitToRemove;
        for (int i = 0; i < 16; i++) {
            // Adding to each byte a set number, each byte has it own number.
            threeBitsPieces[i] += additionTable[i];

            // Modulo the result with 3 and that bit we will remove.
            whichBitToRemove = threeBitsPieces[i] % 3;

            // Now we remove the selected bit an swap the 2 other bits.
            switch (whichBitToRemove) {
                case 0:
                    CoreUtils.setBit(result, i * 2, CoreUtils.getBit(threeBitsPieces, 7));
                    CoreUtils.setBit(result, i * 2 + 1, CoreUtils.getBit(threeBitsPieces, 6));
                    break;

                case 1:
                    CoreUtils.setBit(result, i * 2, CoreUtils.getBit(threeBitsPieces, 7));
                    CoreUtils.setBit(result, i * 2 + 1, CoreUtils.getBit(threeBitsPieces, 5));
                    break;

                case 2:
                    CoreUtils.setBit(result, i * 2, CoreUtils.getBit(threeBitsPieces, 6));
                    CoreUtils.setBit(result, i * 2 + 1, CoreUtils.getBit(threeBitsPieces, 5));
                    break;
            }
        }
        return result;
    }

    /**
     * Expansion  the 32-bit half-block is expanded into 48 bits using an
     * expansion permutation, this is achieved by duplicating half of the bits.
     * The output consists of 48 bits.
     * <p>
     * Key mixing  The result of the expansion is combined with a sub-key using
     * the XOR operation. This sub-key is one of 16 48-bit sub-keys created for
     * each of the 16 rounds of the feistel network that are derived from the
     * main key using the key schedule (which is described bellow).
     * <p>
     * Substitution  after xor'ing the sub-key and expansion, the 48-bit block
     * splits to 16 3 bits pieces, each of thus get added a random number from
     * the additionTable and modulu'ed with 3 and the result will be the bit
     * that will be removed and the 2 other will be swapped. This solution
     * provide the core of the security and it provide the confusion, without
     * it, the cipher would be linear, and trivially breakable.
     * <p>
     * Permutation  finally, the 32 outputs from the twistBox are rearranged
     * according to a fixed permutation, the P-box. than we permuted that result
     * using the P-box and the expansion provides the "confusion and diffusion"
     * respectively, this process that been identified by Claude Shannon in the
     * 1940s as a necessary condition for a secure yet practical cipher.
     */

    private static byte[] f_Function(byte[] R, byte[] key) {
        byte[] result;
        result = CoreUtils.permutation(R, E);
        result = CoreUtils.xor(result, key);
        result = twistBox(result);
        result = CoreUtils.permutation(result, P);
        return result;
    }

    /**
     * The function encrypts/deciphers the given array of bytes with the given
     * sub-keys.
     *
     * @param block     the 64-bit block that we want to handle
     * @param subkeys   the 16, 48-bit, generated sub-keys.
     * @param isDecrypt decide whether we want to encrypt (<code>false</code>) or
     *                  decrypt (<code>true</code>).
     * @return
     */
    private static byte[] blockEncryptDecrypt(byte[] block, byte[][] subkeys, boolean isDecrypt) {
        byte[] result = CoreUtils.permutation(block, IP);
        byte[] L = CoreUtils.getBits(result, 0, IP.length / 2);
        byte[] R = CoreUtils.getBits(result, IP.length / 2, IP.length / 2);

        /**
         * Since this is a symmetric cipher all we need to do is change the
         * order of the sub-keys to change encryption to decyption.
         */
        for (int i = 0; i < 16; i++) {
            byte[] tmpR = R;
            R = f_Function(R, (isDecrypt) ? subkeys[15 - i] : subkeys[i]);
            R = CoreUtils.xor(L, R);
            L = tmpR;
        }

        result = CoreUtils.concatenateBits(R, IP.length / 2, L, IP.length / 2);
        return CoreUtils.permutation(result, IPinverse);
    }

    /**
     * The function encrypts the given vector of bytes using a a fiestel network
     * and CBC.
     *
     * @param input The input byte array to encode.
     * @param key   The 56-bit master key (7-byte array) to use while encoding.
     * @return The encoded text in a byte array.
     */

    public static byte[] encrypt(byte[] input, byte[] key) {
        byte[] iv = "UUUUUUUU".getBytes(); // IV to be of the form: 010101....
        int paddingLength = 8 - input.length % 8;
        int totalLength = input.length + paddingLength;
        byte[] paddedInput = new byte[totalLength];
        System.arraycopy(input, 0, paddedInput, 0, input.length);
        paddedInput[input.length] = (byte) 0x80;

        byte[][] localSubKeys = CoreUtils.subKeysGenerator(key, PC1, PC2, keyShift);
        byte[] result = new byte[totalLength];
        byte[] curBlock = new byte[8];

        for (int offset = 0; offset < totalLength; offset += 8) {
            System.arraycopy(paddedInput, offset, curBlock, 0, 8);
            byte[] encrypted = blockEncryptDecrypt(CoreUtils.xor(curBlock, iv), localSubKeys, false);
            System.arraycopy(encrypted, 0, result, offset, 8);
            iv = encrypted;
        }
        return result;
    }

    /**
     * The function deciphers the given array of bytes using a feistel network
     * and CBC.
     *
     * @param input The input byte array to decode.
     * @param key   The 56-bit master key (7-byte array) to use while decoding.
     * @return The decoded text in a byte array.
     */
    public static byte[] decrypt(byte[] input, byte[] key) {
        byte[] iv = "UUUUUUUU".getBytes(); // initial iv = 010101....
        byte[][] localSubKeys = CoreUtils.subKeysGenerator(key, PC1, PC2, keyShift);
        byte[] result = new byte[input.length];
        byte[] curBlock = new byte[8];

        for (int offset = 0; offset < input.length; offset += 8) {
            System.arraycopy(input, offset, curBlock, 0, 8);
            byte[] nextIv = curBlock.clone();
            byte[] decrypted = CoreUtils.xor(blockEncryptDecrypt(curBlock, localSubKeys, true), iv);
            System.arraycopy(decrypted, 0, result, offset, 8);
            iv = nextIv;
        }
        return CoreUtils.removePadding(result);
    }
}
