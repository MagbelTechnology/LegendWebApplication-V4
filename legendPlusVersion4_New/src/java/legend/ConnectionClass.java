package legend;

import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.Date;
import java.util.UUID;
import java.text.SimpleDateFormat;
import java.util.Base64;
import java.util.Calendar;


import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

import com.magbel.legend.bus.ApprovalRecords;

import legend.objects.PersistenceServiceDAO;
import magma.AssetRecordsBean;

public class ConnectionClass {

    private static final String LEGEND_DS = "java:/legendPlus";
    private static final String FINACLE_DS = "java:/FinacleDataHouse";
    private static final String VASCO_DS = "java:/vascoDS";

    /* =========================================================
       CONNECTION PROVIDERS (THREAD SAFE)
       ========================================================= */

    public Connection getConnection() throws SQLException {
        return lookupDataSource(LEGEND_DS).getConnection();
    }

    public Connection getOracleConnection() throws SQLException {
        return lookupDataSource(FINACLE_DS).getConnection();
    }

    public Connection getConnectionOracleVasco() throws SQLException {
        return lookupDataSource(VASCO_DS).getConnection();
    }

    private DataSource lookupDataSource(String jndiName) throws SQLException {
        try {
            InitialContext ctx = new InitialContext();
            return (DataSource) ctx.lookup(jndiName);
        } catch (NamingException e) {
            throw new SQLException("Unable to lookup datasource: " + jndiName, e);
        }
    }

    /* =========================================================
       SAFE RESOURCE CLOSERS
       ========================================================= */

    public void closeQuietly(Connection con) {
        try {
            if (con != null && !con.isClosed()) {
                con.close();
            }
        } catch (Exception ignored) {}
    }

    public void closeQuietly(Connection con, PreparedStatement ps) {
        closeQuietly(ps);
        closeQuietly(con);
    }

    public void closeQuietly(Connection con, PreparedStatement ps, ResultSet rs) {
        closeQuietly(rs);
        closeQuietly(ps);
        closeQuietly(con);
    }

    public void closeQuietly(Statement st) {
        try {
            if (st != null) {
                st.close();
            }
        } catch (Exception ignored) {}
    }

    public void closeQuietly(ResultSet rs) {
        try {
            if (rs != null) {
                rs.close();
            }
        } catch (Exception ignored) {}
    }

    /* =========================================================
       UTILITY METHODS (UNCHANGED BEHAVIOR)
       ========================================================= */

    public String getIdentity() {
        return UUID.randomUUID().toString();
    }

    public String getEncrypted(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-512");
        md.update(input.getBytes("UTF-8"));
        return Base64.getEncoder().encodeToString(md.digest());
    }

    public String encodeHtmlText(String text) {
        if (text == null) return null;

        StringBuilder encoded = new StringBuilder();
        for (char c : text.toCharArray()) {
            switch (c) {
                case '<': encoded.append("&lt;"); break;
                case '>': encoded.append("&gt;"); break;
                case '&': encoded.append("&amp;"); break;
                case '"': encoded.append("&quot;"); break;
                case ' ': encoded.append("&nbsp;"); break;
                default: encoded.append(c);
            }
        }
        return encoded.toString();
    }

    public String filterFieldValue(String value) {
        if (value == null) return null;
        return value.replace("'", "''");
    }

    public String addMonthToDate(String date, int month) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Date parsedDate = sdf.parse(date);

        Calendar cal = Calendar.getInstance();
        cal.setTime(parsedDate);
        cal.add(Calendar.MONTH, month);

        return sdf.format(cal.getTime());
    }

    public String formatDate(Date date) {
        if (date == null) return null;
        return new SimpleDateFormat("dd/MM/yyyy").format(date);
    }

    public String getMonthPartOfDate(String date) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Date parsedDate = sdf.parse(date);

        Calendar cal = Calendar.getInstance();
        cal.setTime(parsedDate);

        return new SimpleDateFormat("MMMM").format(cal.getTime());
    }

    public String getYearPartOfDate(String date) throws Exception {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        Date parsedDate = sdf.parse(date);
        Calendar cal = Calendar.getInstance();
        cal.setTime(parsedDate);

        return String.valueOf(cal.get(Calendar.YEAR));
    }

    public String getCurrentDate() {
        return new SimpleDateFormat("dd-MM-yyyy").format(new Date());
    }

    /* =========================================================
       SAFE EXAMPLE: VAT RATE (Pattern to follow)
       ========================================================= */

    public String getVatRate() {
        String query = "SELECT VAT_RATE FROM AM_GB_COMPANY";
        String vat = "0";

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(query);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                vat = rs.getString(1) != null ? rs.getString(1) : "0";
            }

        } catch (Exception e) {
            System.out.println("WARN: Error fetching VAT rate -> " + e.getMessage());
        }

        return vat;
    }

}
