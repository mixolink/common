package test.rmi;

import java.util.Arrays;

import com.amituofo.common.kit.remote.RMIRegistry;
import com.amituofo.common.kit.remote.SingleRMIRegistry;

/**
 * 进程 C：通过进程 A 的 RMIHost 查找进程 B 注册的远程接口并调用。
 */
public class ProcessC_InvokeClient {

	public static void main(String[] args) throws Exception {
		String proc = RmiDemoConfig.currentProcessName();
		System.out.println("[Process C - " + proc + "] 正在连接 Host (" + RmiDemoConfig.HOST + ":" + RmiDemoConfig.PORT + ")...");

		RMIRegistry registry = SingleRMIRegistry.getInstance()
//				.withHost(RmiDemoConfig.HOST)
				.withPort(RmiDemoConfig.PORT);

		String[] boundNames = registry.list();
		System.out.println("[Process C - " + proc + "] Host 上当前已注册的服务: " + Arrays.toString(boundNames));

		DemoRemoteService service = (DemoRemoteService) registry.lookup(RmiDemoConfig.SERVICE_NAME);

		String reply = service.sayHello("Process C (" + proc + ")");
		System.out.println("[Process C - " + proc + "] sayHello 返回结果: " + reply);

		int sum = service.add(10, 25);
		System.out.println("[Process C - " + proc + "] add(10, 25) 返回结果: " + sum);
	}
}
