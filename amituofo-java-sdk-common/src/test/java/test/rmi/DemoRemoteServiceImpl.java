package test.rmi;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class DemoRemoteServiceImpl extends UnicastRemoteObject implements DemoRemoteService {
	private static final long serialVersionUID = 1L;

	public DemoRemoteServiceImpl() throws RemoteException {
		super();
	}

	@Override
	public String sayHello(String from) throws RemoteException {
		String proc = RmiDemoConfig.currentProcessName();
		System.out.println("[Process B - " + proc + "] 收到 sayHello 调用, 参数 from=" + from);
		return "Hello, " + from + "! (来自远程进程 B: " + proc + ")";
	}

	@Override
	public int add(int a, int b) throws RemoteException {
		String proc = RmiDemoConfig.currentProcessName();
		int result = a + b;
		System.out.println("[Process B - " + proc + "] 收到 add 调用: " + a + " + " + b + " = " + result);
		return result;
	}
}
