import java.io.FileOutputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.util.Arrays;
import java.util.Map;

import redis.clients.jedis.Jedis;
public class Reciever
{
    private static final int CHUNK_SIZE = 1024;
    public static void main(String arg[]) throws IOException 
    {
        String redisHost = "localhost"; //Local redis
        int port = 9999;
        Jedis jedis = new Jedis(redisHost);
        Map<String, String> metadata = jedis.hgetAll("file_meta");
        String fileName = "received_" + metadata.get("filename"); //Constructs a filename to avoid overwriting the original one
        int totalPackets = Integer.parseInt(metadata.get("total_packets")); //Parses (Breaks) it into many chunks
        byte[][] fileChunks = new byte[totalPackets][];
        DatagramSocket socket = new DatagramSocket(port);
        System.out.println("Waiting for file.");
        int recieved = 0;
        while (recieved<totalPackets)
        {
            byte[] buffer = new byte[CHUNK_SIZE + 4];
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            socket.receive(packet);
            byte[] data = packet.getData();
            int index = ((data[0] & 0xff) << 24) | ((data[1] & 0xff) << 16) | ((data[2] & 0xff) << 8) | (data[3] & 0xff);
            //Reads the first 4 bytes of the packet and reconstructs the packet number (index) using bitwise operations.
            //This ensures packets can be placed in the correct order even if they arrive out of sequence.
            byte[] chunk = Arrays.copyOfRange(data, 4, packet.getLength());
            fileChunks[index] = chunk;
            recieved++;
        }
        //Creates a file, writes chunks in order to reassemble the file
        FileOutputStream fos = new FileOutputStream(fileName);
        for (int i = 0; i < totalPackets; i++) {
            fos.write(fileChunks[i]);
        }

        fos.close();
        socket.close();
        System.out.println("File received and saved as " + fileName);
    }
}