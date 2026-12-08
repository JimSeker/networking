package edu.cs4730.tcpdemo2;

import android.app.Service;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.Formatter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import edu.cs4730.tcpdemo2.databinding.FragmentServerBinding;


public class ServerFragment extends Fragment {

    FragmentServerBinding binding;
    String TAG = "TCPserv2";

    public ServerFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentServerBinding.inflate(inflater, container, false);

        binding.logger.append("\n\n");
        binding.makeconn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                doNetwork stuff = new doNetwork();
                stuff.connect();

            }
        });

        //What is our IP address?
        WifiManager wm = (WifiManager) requireActivity().getSystemService(Service.WIFI_SERVICE);
        //noinspection deprecation    wifi can't return a ipv6, which is what the issue is, formater doesn't support ipv6
        String ip = Formatter.formatIpAddress(wm.getConnectionInfo().getIpAddress());
        binding.logger.append("Server IP address is " + ip + "\n");

        return binding.getRoot();
    }

    private void logThis(String item) {
        binding.logger.append(item + "\n");
    }

    /**
     * Most of the work is done here, so it does not lock the UI thread.  Calls mkmsg, which run on the main thread to do updates.
     * <p>
     * protocol for the example is the server reads in a line and then sends a line.
     * then it closes the connection.
     */
    private class doNetwork {
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler mainHandler = new Handler(Looper.getMainLooper());
        private volatile boolean running = false;
        public PrintWriter out;
        public BufferedReader in;

        public void connect() {
            if (running) return;
            running = true;

            int p = Integer.parseInt(binding.ETport.getText().toString());
            logThis(" Port is " + p);

            executor.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                logThis("Waiting on Connecting...");
                            }
                        });

                        Log.v(TAG, "S: Connecting...");
                        ServerSocket serverSocket = new ServerSocket(p);

                        //socket created, now wait for a connection via accept.
                        Socket client = serverSocket.accept();
                        Log.v(TAG, "S: Receiving...");

                        try {
                            //setup send/receive streams.
                            in = new BufferedReader(new InputStreamReader(client.getInputStream()));
                            out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(client.getOutputStream())), true);

                            //receive the message first.
                            mainHandler.post(() -> logThis("Attempting to receive a message ..."));
                            String str = in.readLine();
                            mainHandler.post(() -> logThis("received a message:\n" + str));

                            //now send a message.
                            String message = "Hello from server android emulator";
                            mainHandler.post(() -> logThis("Attempting to send message ..."));
                            out.println(message);
                            mainHandler.post(() -> logThis("Message sent..."));

                            //now close down the send/receive streams.
                            in.close();
                            out.close();

                        } catch (Exception e) {
                            mainHandler.post(() -> logThis("Error happened sending/receiving"));
                        } finally {
                            mainHandler.post(() -> logThis("We are done, closing connection"));
                            client.close();  //close the client connection
                            serverSocket.close();  //finally close down the server side as well.
                        }
                    } catch (Exception e) {
                        mainHandler.post(() -> logThis("Unable to connect..."));
                        e.printStackTrace();
                    }
                }
            });
        }
    }
}