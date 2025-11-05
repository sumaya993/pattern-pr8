import java.io.FileWriter;
import java.io.IOException;

interface IInternalDeliveryService {
    void deliverOrder(String orderId);
    String getDeliveryStatus(String orderId);
    double calculateCost(double weight, double distance);
}

class InternalDeliveryService implements IInternalDeliveryService {
    @Override
    public void deliverOrder(String orderId) {
        System.out.println("Заказ " + orderId + " доставлен внутренней службой Дильназ.");
        log("Internal: заказ " + orderId + " доставлен через ДильназDelivery.");
    }

    @Override
    public String getDeliveryStatus(String orderId) {
        return "Статус заказа " + orderId + ": доставлен.";
    }

    @Override
    public double calculateCost(double weight, double distance) {
        return weight * distance * 0.5;
    }

    private void log(String msg) {
        try (FileWriter fw = new FileWriter("delivery_log.txt", true)) {
            fw.write(msg + "\n");
        } catch (IOException e) {
            System.out.println("Ошибка логирования: " + e.getMessage());
        }
    }
}

class ExternalLogisticsServiceA {
    public void shipItem(int itemId) {
        System.out.println("External A: отправка товара #" + itemId + " через СумаяExpress.");
    }

    public String trackShipment(int shipmentId) {
        return "External A: отправка #" + shipmentId + " в пути через СумаяExpress.";
    }

    public double getShippingPrice(double w, double d) {
        return w * d * 0.8;
    }
}

class ExternalLogisticsServiceB {
    public void sendPackage(String info) {
        System.out.println("External B: посылка " + info + " отправлена через ЖеңісCargo.");
    }

    public String checkPackageStatus(String code) {
        return "External B: статус посылки " + code + ": в пути.";
    }

    public double computePrice(double w, double d) {
        return 300 + w * d * 0.3;
    }
}

class ExternalLogisticsServiceC {
    public void initiateDelivery(String details) {
        System.out.println("External C: доставка " + details + " начата через МадиярTrans.");
    }

    public String queryDelivery(String ref) {
        return "External C: " + ref + " доставляется через МадиярTrans.";
    }

    public double calcFee(double w, double d) {
        return w * d * 0.45 + 100;
    }
}

class LogisticsAdapterA implements IInternalDeliveryService {
    private ExternalLogisticsServiceA a;

    public LogisticsAdapterA(ExternalLogisticsServiceA a) {
        this.a = a;
    }

    @Override
    public void deliverOrder(String orderId) {
        try {
            a.shipItem(orderId.hashCode());
            log("AdapterA: доставка " + orderId + " через СумаяExpress.");
        } catch (Exception e) {
            System.out.println("Ошибка при доставке через СумаяExpress: " + e.getMessage());
        }
    }

    @Override
    public String getDeliveryStatus(String orderId) {
        return a.trackShipment(orderId.hashCode());
    }

    @Override
    public double calculateCost(double weight, double distance) {
        return a.getShippingPrice(weight, distance);
    }

    private void log(String msg) {
        try (FileWriter fw = new FileWriter("delivery_log.txt", true)) {
            fw.write(msg + "\n");
        } catch (IOException e) {
            System.out.println("Ошибка логирования: " + e.getMessage());
        }
    }
}

class LogisticsAdapterB implements IInternalDeliveryService {
    private ExternalLogisticsServiceB b;

    public LogisticsAdapterB(ExternalLogisticsServiceB b) {
        this.b = b;
    }

    @Override
    public void deliverOrder(String orderId) {
        try {
            b.sendPackage(orderId);
            log("AdapterB: доставка " + orderId + " через ЖеңісCargo.");
        } catch (Exception e) {
            System.out.println("Ошибка при доставке через ЖеңісCargo: " + e.getMessage());
        }
    }

    @Override
    public String getDeliveryStatus(String orderId) {
        return b.checkPackageStatus(orderId);
    }

    @Override
    public double calculateCost(double weight, double distance) {
        return b.computePrice(weight, distance);
    }

    private void log(String msg) {
        try (FileWriter fw = new FileWriter("delivery_log.txt", true)) {
            fw.write(msg + "\n");
        } catch (IOException e) {
            System.out.println("Ошибка логирования: " + e.getMessage());
        }
    }
}

class LogisticsAdapterC implements IInternalDeliveryService {
    private ExternalLogisticsServiceC c;

    public LogisticsAdapterC(ExternalLogisticsServiceC c) {
        this.c = c;
    }

    @Override
    public void deliverOrder(String orderId) {
        try {
            c.initiateDelivery(orderId);
            log("AdapterC: доставка " + orderId + " через МадиярTrans.");
        } catch (Exception e) {
            System.out.println("Ошибка при доставке через МадиярTrans: " + e.getMessage());
        }
    }

    @Override
    public String getDeliveryStatus(String orderId) {
        return c.queryDelivery(orderId);
    }

    @Override
    public double calculateCost(double weight, double distance) {
        return c.calcFee(weight, distance);
    }

    private void log(String msg) {
        try (FileWriter fw = new FileWriter("delivery_log.txt", true)) {
            fw.write(msg + "\n");
        } catch (IOException e) {
            System.out.println("Ошибка логирования: " + e.getMessage());
        }
    }
}

class DeliveryServiceFactory {
    public static IInternalDeliveryService getService(String type) {
        switch (type.toLowerCase()) {
            case "internal":
                return new InternalDeliveryService();
            case "a":
                return new LogisticsAdapterA(new ExternalLogisticsServiceA());
            case "b":
                return new LogisticsAdapterB(new ExternalLogisticsServiceB());
            case "c":
                return new LogisticsAdapterC(new ExternalLogisticsServiceC());
            default:
                throw new IllegalArgumentException("Неизвестный тип службы: " + type);
        }
    }
}

public class delivery {
    public static void main(String[] args) {
        System.out.println("=== Тест системы логистики ===\n");

        IInternalDeliveryService s1 = DeliveryServiceFactory.getService("internal");
        s1.deliverOrder("ORD-001");
        System.out.println(s1.getDeliveryStatus("ORD-001"));
        System.out.println("Стоимость: " + s1.calculateCost(10, 50) + " ₸\n");

        IInternalDeliveryService s2 = DeliveryServiceFactory.getService("a");
        s2.deliverOrder("ORD-002");
        System.out.println(s2.getDeliveryStatus("ORD-002"));
        System.out.println("Стоимость: " + s2.calculateCost(8, 70) + " ₸\n");

        IInternalDeliveryService s3 = DeliveryServiceFactory.getService("b");
        s3.deliverOrder("ORD-003");
        System.out.println(s3.getDeliveryStatus("ORD-003"));
        System.out.println("Стоимость: " + s3.calculateCost(5, 100) + " ₸\n");

        IInternalDeliveryService s4 = DeliveryServiceFactory.getService("c");
        s4.deliverOrder("ORD-004");
        System.out.println(s4.getDeliveryStatus("ORD-004"));
        System.out.println("Стоимость: " + s4.calculateCost(12, 80) + " ₸\n");

        System.out.println("=== Логирование завершено (см. файл delivery_log.txt) ===");
    }
}