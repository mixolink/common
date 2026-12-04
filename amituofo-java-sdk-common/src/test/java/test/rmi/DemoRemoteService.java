package test.rmi;

import java.rmi.Remote;
import java.rmi.RemoteException;

public interface DemoRemoteService extends Remote {

	String sayHello(String from) throws RemoteException;

	int add(int a, int b) throws RemoteException;
}
