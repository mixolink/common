package test.rmi;

import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.CountDownLatch;

import com.amituofo.common.kit.remote.RMIRegistry;
import com.amituofo.common.kit.remote.SingleRMIRegistry;

/**
 * 进程 B：作为客户端连接到进程 A 的 RMIHost，并注册远程服务实现。
 */
public class ProcessB_RegisterClient {

	public static void main(String[] args) throws Exception {
		String proc = RmiDemoConfig.currentProcessName();
		// 指定本地导出地址，避免多网卡环境下 Stub 暴露不可达 IP
//		System.setProperty("java.rmi.server.hostname", RmiDemoConfig.HOST);

		DemoRemoteServiceImpl service = new DemoRemoteServiceImpl();

		RMIRegistry registry = SingleRMIRegistry.getInstance()
//				.withHost(RmiDemoConfig.HOST)
				.withPort(RmiDemoConfig.PORT);

		registry.rebind(RmiDemoConfig.SERVICE_NAME, service);
		System.out.println("[Process B - " + proc + "] 已向 Host (" + RmiDemoConfig.HOST + ":" + RmiDemoConfig.PORT
				+ ") 注册远程服务: " + RmiDemoConfig.SERVICE_NAME);
		System.out.println("[Process B - " + proc + "] 等待其他进程调用...");

		CountDownLatch latch = new CountDownLatch(1);
		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			try {
				registry.unbind(RmiDemoConfig.SERVICE_NAME);
				UnicastRemoteObject.unexportObject(service, true);
				System.out.println("[Process B - " + proc + "] 已注销服务并退出。");
			} catch (Exception e) {
				e.printStackTrace();
			} finally {
				latch.countDown();
			}
		}));

		latch.await();
	}
}
