setwd("C:\\Users\\Admin\\Downloads\\SemiDisplayOpticNet")
library(extrafont)

################################## Libraries ###################################

library(ggplot2)
library(gridExtra)
library(tidyverse)
library(plyr)

# setup
options(scipen = 999)
theme_set(theme_bw())

############################# Define colors  ##################################

#COLORS
cbn_color1 = "#000000"
cbn_color2 = "#2A363B"

dsn_color1 = "#325387"
dsn_color2 = "#87C8E6" ##CF4F4F"

sn_color1 = "#B53131"
sn_color2 = "#ffffff"

other1 = "#6C5B7B"
other2 = "#87C8E6"
other3 = "#BEDCEB"

############################# Define imgs paremeters ######################

scale_imgs <- 1

IMG_height = 15
IMG_width = 20

text_size <- 30
x_title_size <- 25
y_title_size <- 25
x_text_size <- 25
y_text_size <- 25

num_sim <- 1

datasets <- c("bursty-0.4-1", "skewed-1-0.4", "tor") #, "facebookDS", "hpcDS-exact_boxlib_cns_nospec_large", "pfabDS-trace_0_5")

for (dataset in datasets) {
  
  throughput.table <- read.csv(paste0(".\\csv_data\\",dataset,"\\throughput.csv"))
  
  throughput.table$sorted_abbrev <- factor(throughput.table$project, levels = c( "CBN", "DSN", "SN" , "OOLS(CBN)", "OOLS(DSN)", "OOLS(SN)"))  
  
  
  throughput.plot <- ggplot(throughput.table, aes(x = value, fill = sorted_abbrev)) +
    geom_density(aes(y = ..count..), alpha = 0.67) 
  
  # Modify theme components -------------------------------------------
  throughput.plot <- throughput.plot + theme(text = element_text(family="Times", size = text_size),
                                             plot.title = element_blank(),
                                             plot.subtitle = element_blank(),
                                             plot.caption = element_blank(),
                                             axis.title.x = element_text(size = x_title_size),
                                             axis.title.y = element_text(size = y_title_size),
                                             axis.text.x = element_text(size = x_text_size, color = "black"),
                                             axis.text.y = element_text(size = y_text_size, color = "black"),
                                             #legend.text = element_text(size = text_size),
                                             legend.title = element_blank(),
                                             legend.position = c(0.75, 0.77))
  #facet_grid(. ~ size)
  
  throughput.plot <- throughput.plot + theme(panel.grid.minor = element_blank(),
                                             panel.grid.major = element_blank()) +
    labs(x = expression(paste("Time (rounds) x", 10^4)), y = "Requests completed/round") +
    scale_fill_manual(values = c(cbn_color1, dsn_color1, sn_color1, cbn_color2, dsn_color2, sn_color2)) + 
    scale_y_continuous(lim = c(0, 2.0), breaks = seq(0, 5, 0.2)) +
    scale_x_continuous(labels = function(x){paste0(x/10000)}, limits = c(0, 70000))
  
  plot(throughput.plot)
  
  ggsave(filename = paste0("./output/",dataset,"/final/throughput.pdf"), units = "cm",
         width = IMG_width, height = IMG_height, scale = scale_imgs)
  
}