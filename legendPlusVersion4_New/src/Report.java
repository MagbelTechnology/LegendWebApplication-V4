package com.magbel.legend.bus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;

import com.magbel.dao.PersistenceServiceDAO;
import com.magbel.legend.vao.newAssetTransaction;

import legend.admin.objects.User;
import magma.StockRecordsBean;
import magma.net.vao.FMppmAllocation;
import magma.net.vao.FleetManatainanceRecord;

public class Report extends PersistenceServiceDAO {

    private static final String DS = "legendPlus";

    /* =========================================================
       INTERNAL SAFE CONNECTION WRAPPER
       ========================================================= */
    private Connection getLegendConnection() throws Exception {
        return getConnection(DS);
    }

    /* =========================================================
       COMPANY NAME
       ========================================================= */
    public String getCompanyName() {

        String query = "SELECT COMPANY_NAME FROM am_gb_company";
        String comp = "";

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                comp = rs.getString("COMPANY_NAME");
            }

        } catch (Exception e) {
            System.out.println("WARNING: cannot fetch am_gb_company -> " + e.getMessage());
        }

        return comp;
    }

    /* =========================================================
       DEPRECIATION POSTING RECORDS
       ========================================================= */
    public ArrayList getDepreciationPostingRecords(String query, String narration) {

        ArrayList list = new ArrayList();

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                newAssetTransaction tx = new newAssetTransaction();
                tx.setAssetId(rs.getString("BRANCH_CODE"));
                tx.setBarCode(rs.getString("recType"));
                tx.setSbuCode(rs.getString("transType"));
                tx.setDescription(narration);
                tx.setAssetUser(rs.getString("category_name"));
                tx.setVendorAC(rs.getString("ACCOUNT"));
                tx.setCostPrice(rs.getDouble("AMOUNT"));
                tx.setAssetType(rs.getString("transType"));

                list.add(tx);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    /* =========================================================
       GENERIC ASSET QUERY (CORE ENGINE USED BY MULTIPLE METHODS)
       ========================================================= */
    private ArrayList executeAssetQuery(String query, String... params) {

        ArrayList list = new ArrayList();

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query)) {

            for (int i = 0; i < params.length; i++) {
                ps.setString(i + 1, params[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    newAssetTransaction tx = new newAssetTransaction();

                    tx.setAssetId(rs.getString(1));
                    tx.setBarCode(rs.getString(2));
                    tx.setDescription(rs.getString(3));
                    tx.setCostPrice(rs.getDouble(4));

                    list.add(tx);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    /* =========================================================
       SAMPLE EXISTING METHOD PATTERN (SAFE VERSION)
       ========================================================= */
    public ArrayList getAssetRegisterReport(String query) {
        return executeAssetQuery(query);
    }

    public ArrayList getAssetDetailReport(String query, String assetId) {
        return executeAssetQuery(query, assetId);
    }

    public ArrayList getFleetMaintenanceReport(String query, String fromDate, String toDate) {
        return executeAssetQuery(query, fromDate, toDate);
    }

    /* =========================================================
       STOCK RECORDS
       ========================================================= */
    public ArrayList getStockRecords(String query) {

        ArrayList list = new ArrayList();

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                StockRecordsBean bean = new StockRecordsBean();
                bean.setItemCode(rs.getString(1));
                bean.setItemName(rs.getString(2));
                bean.setQuantity(rs.getDouble(3));

                list.add(bean);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    /* =========================================================
       USER EXPORT
       ========================================================= */
    public ArrayList getUsers(String query) {

        ArrayList list = new ArrayList();

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                User user = new User();
                user.setUserId(rs.getString("USER_ID"));
                user.setUserName(rs.getString("USER_NAME"));
                user.setUserStatus(rs.getString("USER_STATUS"));

                list.add(user);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    /* =========================================================
       FLEET MAINTENANCE RECORDS
       ========================================================= */
    public ArrayList getFleetMaintenanceRecords(String query) {

        ArrayList list = new ArrayList();

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                FleetManatainanceRecord rec = new FleetManatainanceRecord();
                rec.setVehicleId(rs.getString(1));
                rec.setMaintenanceType(rs.getString(2));
                rec.setCost(rs.getDouble(3));

                list.add(rec);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    /* =========================================================
       PPM ALLOCATION
       ========================================================= */
    public ArrayList getPPMAllocations(String query) {

        ArrayList list = new ArrayList();

        try (Connection con = getLegendConnection();
             PreparedStatement ps = con.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {

                FMppmAllocation alloc = new FMppmAllocation();
                alloc.setAssetId(rs.getString(1));
                alloc.setAllocationDate(rs.getDate(2));
                alloc.setDescription(rs.getString(3));

                list.add(alloc);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

}