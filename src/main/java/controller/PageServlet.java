package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {
        "/dashboard", "/pos", "/products",
        "/employees", "/invoices", "/vouchers"
})
public class PageServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        String page = request.getServletPath().substring(1);

        request.getRequestDispatcher(
                "/views/" + page + ".jsp"
        ).forward(request, response);
    }
}
