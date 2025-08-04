import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket; //To store redis metadata
import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;

import redis.clients.jedis.Jedis;

public class Sender
{
    private static final int CHUNK_SIZE = 1024;
    public static void main(String arg[]) throws IOException
    {
        System.out.println("Running Sender!");
        String filePath = "Hey.txt";
        String redisHost = "192.168.1.1"; //Reciever
        String recieverIP = "192.168.1.1";
        int port = 9999;
        File file = new File(filePath);
        long fileSize = file.length();
        int totalPackets = (int) Math.ceil((double)fileSize / CHUNK_SIZE); //Total number of UDP packets sent, calculated using ceil function
        String fileName = file.getName();
        Jedis jedis = new Jedis(redisHost); // Connect to Redis and add Metadata (Data about data)
        Map<String, String> metadata = new HashMap<>();
        metadata.put("filename", fileName);
        metadata.put("size", String.valueOf(fileSize));
        metadata.put("total_packets", String.valueOf(totalPackets));
        jedis.hset("file_meta", metadata);
        //Send file over UDP
        DatagramSocket socket = new DatagramSocket();
        byte[] buffer = new byte[CHUNK_SIZE];
        FileInputStream fis = new FileInputStream(file);
        for(int i = 0; i<totalPackets; i++)
        {
            int bytesRead = fis.read(buffer);
            byte[] packetData = new byte[bytesRead + 4];
            packetData[0] = (byte) (i>>24); //Prefixed packet size
            packetData[1] = (byte) (i>>16);
            packetData[2] = (byte) (i>>8);
            packetData[3] = (byte) (i);
            System.arraycopy(buffer, 0 ,packetData, 4, bytesRead); //Copies from buffer and onto packetData 
            DatagramPacket packet = new DatagramPacket(packetData, packetData.length, InetAddress.getByName(recieverIP), port); //Creates UDP packet to the reciever's IP and port
            socket.send(packet);
        }
        fis.close();
        socket.close();
        System.out.println("File sent successfully!");
    }
}