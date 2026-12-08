package edu.cs4730.tcpdemo2;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import java.net.InetAddress;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import edu.cs4730.tcpdemo2.databinding.FragmentClientBinding;

public class ClientFragment extends Fragment {
    FragmentClientBinding binding;

    public ClientFragment() {
        // Required empty public constructor
    }


    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        binding = FragmentClientBinding.inflate(inflater, container, false);
        binding.logger.append("\n");
        //This address is the localhost for the computer the emulator is running on.  If you are running
        //tcpserv in another emulator on the same machine, use this address
        binding.EThostname.setText("10.0.2.2");
        //This would be more running on the another phone or different host and likely not this ip address either.
        //hostname.setText("10.121.174.200");

        binding.makeconn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doNetwork stuff = new doNetwork();
                stuff.connect();
            }
        });

        return binding.getRoot();
    }

    private void logThis(String item) {
        binding.logger.append(item + "\n");
    }

    /**
     * this code does most of the work in an executor, instead of declaring a thread.
     * It then uses the use a mainHandler (which could also be runUI method too) to append the logger.
     */
    class doNetwork {
        private final ExecutorService executor = Executors.newSingleThreadExecutor();
        private final Handler mainHandler = new Handler(Looper.getMainLooper());
        private volatile boolean running = false;
        public PrintWriter out;
        public BufferedReader in;

        public void connect() {
            if (running) return;
            running = true;

            int p = Integer.parseInt(binding.ETport.getText().toString());
            String h = binding.EThostname.getText().toString();
            logThis("host is " + h );
            logThis(" Port is " + p );

            //Now the "threading" using the executor.
            executor.execute(new Runnable() {
                @Override
                public void run() {
                    try {
                        InetAddress serverAddr = InetAddress.getByName(h);
                        //long form, not a lambda function, but the rest are in lambda function.
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                logThis("Attempt Connecting..." + h);
                            }
                        });
                        Socket socket = new Socket(serverAddr, p);
                        String message = "Hello from Client android emulator";

                        //made connection, set up the read (in) and write (out)
                        out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream())), true);
                        in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

                        //now send a message to the server and then read back the response.
                        try {
                            //write a message to the server
                            mainHandler.post(() -> logThis("Attempting to send message ..."));
                            out.println(message);
                            mainHandler.post(() -> logThis("Message sent..."));

                            //read back a message from the server.
                            mainHandler.post(() -> logThis("Attempting to receive a message ..."));
                            String str = in.readLine();
                            mainHandler.post(() -> logThis("received a message:\n" + str));

                            mainHandler.post(() -> logThis("We are done, closing connection"));
                        } catch (Exception e) {
                            mainHandler.post(() -> logThis("Error happened sending/receiving"));
                        } finally {
                            in.close();
                            out.close();
                            socket.close();
                        }

                    } catch (Exception e) {
                        mainHandler.post(() -> logThis("Unable to connect..."));
                    } finally {
                        running = false;
                    }
                }
            });
        }
    }
}