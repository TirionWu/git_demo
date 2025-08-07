
package com.botaowu.sql_learn;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class Java_sql {
    public static void main(String[] args) {
        String url = "jdbc:sqlite:learn.db";
        
        try (Connection conn= DriverManager.getConnection(url);){
            
            
            if(conn != null)
            {
                System.out.println("数据库连接成功！");
                Statement statement = conn.createStatement();
                statement.execute("CREATE TABLE IF NOT EXISTS students (id integer primary key ,name text);");
                ResultSet rs = statement.executeQuery("SELECT * FROM students;");
                for(int i=0;i<rs.getMetaData().getColumnCount();i++){
                    System.out.print(rs.getMetaData().getColumnName(i+1));
                }
                System.out.println();
                while(rs.next())
                {
                    for(int i=0;i<rs.getMetaData().getColumnCount();i++){
                        System.out.print(rs.getObject(i+1)+" ");
                    }
                    System.out.println();
                }
                rs.close();
                statement.execute("INSERT INTO students (id,name) values(14,'Bob');");
                statement.execute("INSERT INTO students (id,name) values(5,'Alice');");
                 rs = statement.executeQuery("SELECT * FROM students;");
                while(rs.next())
                {
                    System.out.println("Students ID:"+ rs.getInt("id")+"Students Name:"+ rs.getString("name"));
                }
            }
        }
        catch (SQLException e) {
            System.out.println("数据库连接失败！"+e.getMessage());
            e.printStackTrace();
        }

        
    
    }
}