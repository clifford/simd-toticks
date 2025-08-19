package org.example.core;

public class OrderMatch {
    public static final int MSG_TYPE_ID = 10;
    public int usr;
    public int cur;
    public String side;
    public double qty;
    public double price;

    public OrderMatch(int usr, int cur, String side, double qty, double price) {
        this.usr = usr;
        this.cur = cur;
        this.side = side;
        this.qty = qty;
        this.price = price;
    }

    public int getUsr() {
        return usr;
    }

    public int getCur() {
        return cur;
    }

    public String getSide() {
        return side;
    }

    public double getQty() {
        return qty;
    }

    public double getPrice() {
        return price;
    }

    @Override
    public String toString() {
        return String.format("OrderMatch{usr='%s', cur='%s', side='%s', qty=%f, price=%f}",
                usr, cur, side, qty, price);
    }
}

