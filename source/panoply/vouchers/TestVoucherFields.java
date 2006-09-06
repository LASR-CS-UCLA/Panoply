package panoply.vouchers;

import java.util.Date;

import panoply.sphere.SphereID;

public class TestVoucherFields {

    /**
     * @param args
     */
    public static void main(String[] args)
    throws Exception
    {
        SocialVoucher sv = new SocialVoucher(new Date(),new Date(),"src","dst","");
        sv.appendSubField(VoucherOptions.CERTIFICATE,("Certificate 1").getBytes());
        sv.appendSubField(VoucherOptions.CERTIFICATE,("Certificate 2").getBytes());
        System.out.println("Voucher certification: " + new String(sv.getSubField(VoucherOptions.CERTIFICATE)));
        System.out.println("Voucher certification: " + new String(sv.getSubField(VoucherOptions.CERTIFICATE)));
        System.out.println("Voucher certification: " + new String(sv.extractSubField(VoucherOptions.CERTIFICATE)));
        System.out.println("Voucher certification: " + new String(sv.extractSubField(VoucherOptions.CERTIFICATE)));
        if(sv.getSubField(VoucherOptions.CERTIFICATE) != null)
            System.out.println("Voucher certification: " + new String(sv.extractSubField(VoucherOptions.CERTIFICATE)));
        else
            System.out.println("No more certifications");
    }

}
