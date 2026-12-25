package it.mourad.arabiatv;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import static org.junit.Assert.*;

public class DlnaPlaybackTest {
    /** Mock TV: answers GetTransportInfo with the given states in order, repeating the last one. */
    private static DlnaClient.Playback ask(String status,String... states) throws Exception {
        try(ServerSocket server=new ServerSocket(0,8,InetAddress.getByName("127.0.0.1"))) {
            Thread worker=new Thread(()->{
                try{for(int i=0;;i++)try(Socket socket=server.accept()) {
                    BufferedReader reader=new BufferedReader(new InputStreamReader(socket.getInputStream(),StandardCharsets.UTF_8));
                    String line;int length=0;
                    while((line=reader.readLine())!=null&&!line.isEmpty())if(line.toLowerCase().startsWith("content-length:"))length=Integer.parseInt(line.substring(15).trim());
                    for(int read=0;read<length;read++)reader.read();
                    byte[] body=("<s:Envelope xmlns:s='http://schemas.xmlsoap.org/soap/envelope/'><s:Body><u:GetTransportInfoResponse xmlns:u='urn:schemas-upnp-org:service:AVTransport:1'><CurrentTransportState>"+states[Math.min(i,states.length-1)]+"</CurrentTransportState><CurrentTransportStatus>"+status+"</CurrentTransportStatus></u:GetTransportInfoResponse></s:Body></s:Envelope>").getBytes(StandardCharsets.UTF_8);
                    OutputStream output=socket.getOutputStream();
                    output.write(("HTTP/1.1 200 OK\r\nContent-Length: "+body.length+"\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));output.write(body);output.flush();
                }}catch(IOException closed){}
            });
            worker.setDaemon(true);worker.start();
            return DlnaClient.confirmPlayback(new DlnaClient.Device("TV","urn:schemas-upnp-org:service:AVTransport:1",URI.create("http://127.0.0.1:"+server.getLocalPort()+"/control")),3,10);
        }
    }
    @Test public void stoppedWhileLoadingThenPlayingIsSuccess() throws Exception {assertEquals(DlnaClient.Playback.PLAYING,ask("OK","STOPPED","TRANSITIONING","PLAYING"));}
    @Test public void tvThatNeverStartsIsAFailure() throws Exception {assertEquals(DlnaClient.Playback.FAILED,ask("OK","TRANSITIONING","STOPPED"));}
    @Test public void reportedErrorIsAFailure() throws Exception {assertEquals(DlnaClient.Playback.FAILED,ask("ERROR_OCCURRED","TRANSITIONING"));}
    @Test public void stillLoadingIsUnknown() throws Exception {assertEquals(DlnaClient.Playback.UNKNOWN,ask("OK","TRANSITIONING"));}
}
